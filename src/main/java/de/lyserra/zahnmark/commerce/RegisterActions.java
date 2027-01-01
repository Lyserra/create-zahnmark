package de.lyserra.zahnmark.commerce;

import de.lyserra.zahnmark.colony.Colonies;
import net.minecraft.server.level.ServerLevel;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.note.NoteItem;
import de.lyserra.zahnmark.currency.Authenticity;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import de.lyserra.zahnmark.bank.Account;
import de.lyserra.zahnmark.bank.Bank;
import de.lyserra.zahnmark.bank.BankActions;
import de.lyserra.zahnmark.bank.CardData;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.bank.Result;
import de.lyserra.zahnmark.bank.Throttle;
import de.lyserra.zahnmark.bank.Transaction;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.network.RegisterActionPayload;
import de.lyserra.zahnmark.network.RegisterStatePayload;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Carries out what seller and customer ask for at a cash register. */
public final class RegisterActions {
    private RegisterActions() {
    }

    public static void handle(RegisterActionPayload request, ServerPlayer player) {
        if (!player.isAlive() || !Throttle.allow(player) || !player.level().isLoaded(request.pos())
                || !player.canInteractWithBlock(request.pos(), 4.0)
                || !(player.level().getBlockEntity(request.pos()) instanceof CashRegisterBlockEntity register)) {
            return;
        }
        Ledger ledger = Bank.get(player.server);
        boolean seller = register.isOwner(player.getUUID());
        Result result = switch (request.action()) {
            case LINK -> {
                if (!seller) {
                    yield Result.NOT_OWNER;
                }
                Account account = ledger.find(request.text()).orElse(null);
                if (account == null) {
                    yield Result.NO_ACCOUNT;
                }
                if (!account.canCollect(player.getUUID())) {
                    yield Result.NO_ACCESS;
                }
                register.setIban(account.iban());
                yield Result.OK;
            }
            case ADD -> !seller ? Result.NOT_OWNER
                    : register.addPosition(new Position(request.text(), request.amount()).cleaned()) ? Result.OK
                    : Result.INVALID_AMOUNT;
            case CLEAR -> {
                if (!seller) {
                    yield Result.NOT_OWNER;
                }
                register.clearPositions();
                yield Result.OK;
            }
            case PAY_CASH, PAY_CARD -> pay(ledger, register, player, request);
        };
        sync(player, register, result.translationKey(), false);
    }

    private static Result pay(Ledger ledger, CashRegisterBlockEntity register, ServerPlayer player,
                              RegisterActionPayload request) {
        List<Position> positions = register.positions();
        Account shop = ledger.find(register.iban()).orElse(null);
        if (shop == null) {
            return Result.NO_ACCOUNT;
        }
        long total;
        try {
            total = Position.total(positions);
        } catch (ArithmeticException e) {
            return Result.INVALID_AMOUNT;
        }
        if (total <= 0) {
            return Result.INVALID_AMOUNT;
        }
        if (total != request.amount()) {
            return Result.PRICE_CHANGED;
        }
        String name = player.getGameProfile().getName();
        long now = System.currentTimeMillis();
        boolean byCard = request.action() == RegisterActionPayload.Action.PAY_CARD;
        long before = shop.balance();
        Result result;
        if (byCard) {
            CardData card = heldCard(player);
            result = card == null ? Result.NO_CARD
                    : ledger.payByCard(card.iban(), card.id(), request.text(), shop.iban(), name, total, "",
                    Transaction.Type.CARD, now);
        } else {
            result = payCash(ledger, register, player, shop, total, name, now);
        }
        if (result.ok()) {
            tax(ledger, register, shop, shop.balance() - before, now);
            ItemStack receipt = new ItemStack(ZmItems.RECEIPT.get());
            receipt.set(ZmDataComponents.RECEIPT, new ReceiptData(shop.name(), shop.iban(), positions, now, byCard));
            player.getInventory().placeItemBackInInventory(receipt);
            register.clearPositions();
        }
        return result;
    }

    /** Passes the city's share of what a sale brought in on to the city the register stands in. */
    private static void tax(Ledger ledger, CashRegisterBlockEntity register, Account shop, long income, long now) {
        if (income <= 0 || !(register.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Colonies.mintAt(level, register.getBlockPos()).ifPresent(mint -> {
            MintRegistry.Treasury treasury = MintRegistry.get(level.getServer()).treasury(mint.id());
            long share = income * treasury.taxPermille() / 1000;
            if (share > 0 && !treasury.iban().equals(shop.iban())) {
                ledger.collect(shop.iban(), treasury.iban(), mint.city(), share, "", Transaction.Type.TAX, now);
            }
        });
    }

    private static CardData heldCard(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            CardData card = player.getItemInHand(hand).get(ZmDataComponents.CARD);
            if (card != null) {
                return card;
            }
        }
        return null;
    }

    /**
     * Takes the customer's smallest money first until the price is covered and hands back the change.
     * A register without a verifier cannot tell forgeries apart: it takes them at face value, but they
     * end up in the drawer instead of on the account, and change is only ever given out of real money.
     */
    public static Result payCash(Ledger ledger, CashRegisterBlockEntity register, ServerPlayer player, Account shop,
                          long total, String name, long now) {
        Inventory inventory = player.getInventory();
        List<Integer> genuine = new ArrayList<>();
        List<Integer> forged = new ArrayList<>();
        long available = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!Currency.isMoney(stack)) {
                continue;
            }
            Authenticity authenticity = Currency.authenticity(player.server, stack);
            if (authenticity.legalTender()) {
                genuine.add(slot);
                available = Math.addExact(available, Currency.faceValue(stack));
            } else if (authenticity == Authenticity.COUNTERFEIT && !register.hasVerifier()) {
                forged.add(slot);
            }
        }
        Comparator<Integer> byValue = Comparator.comparingLong(slot -> Currency.unitValue(inventory.getItem(slot)));
        forged.sort(byValue.reversed());
        long forgedValue = 0;
        Map<Integer, Integer> forgedTaken = new LinkedHashMap<>();
        ItemStackHandler drawer = new ItemStackHandler(CashRegisterBlockEntity.DRAWER_SLOTS);
        for (int slot = 0; slot < drawer.getSlots(); slot++) {
            drawer.setStackInSlot(slot, register.drawer().getStackInSlot(slot).copy());
        }
        for (int slot : forged) {
            ItemStack stack = inventory.getItem(slot);
            long each = Currency.unitValue(stack);
            int count = (int) Math.min(stack.getCount(), (total - forgedValue) / each);
            if (count > 0 && ItemHandlerHelper.insertItemStacked(drawer, stack.copyWithCount(count), false).isEmpty()) {
                forgedTaken.put(slot, count);
                forgedValue += each * count;
            }
        }
        long due = total - forgedValue;
        if (available < due) {
            return Result.INSUFFICIENT_FUNDS;
        }
        if (due > 0) {
            Result check = ledger.checkCredit(shop.iban(), due);
            if (!check.ok()) {
                return check;
            }
        }
        forgedTaken.forEach((slot, count) ->
                ItemHandlerHelper.insertItemStacked(register.drawer(), inventory.getItem(slot).split(count), false));
        genuine.sort(byValue);
        long taken = 0;
        for (int slot : genuine) {
            if (taken >= due) {
                break;
            }
            ItemStack stack = inventory.getItem(slot);
            long each = Currency.unitValue(stack);
            int count = (int) Math.min(stack.getCount(), (due - taken + each - 1) / each);
            Currency.seal(stack).filter(seal -> stack.getItem() instanceof NoteItem)
                    .ifPresent(seal -> MintRegistry.get(player.server).redeem(seal, each * count));
            stack.shrink(count);
            taken += each * count;
        }
        Result result = due == 0 ? Result.OK : ledger.credit(shop.iban(), name, due, "", Transaction.Type.SALE, now);
        BankActions.payOut(player, result.ok() ? taken - due : taken);
        return result;
    }

    public static void emptyDrawer(ServerPlayer player, CashRegisterBlockEntity register) {
        if (!register.isOwner(player.getUUID())) {
            return;
        }
        boolean found = false;
        for (int slot = 0; slot < register.drawer().getSlots(); slot++) {
            ItemStack stack = register.drawer().extractItem(slot, 64, false);
            if (!stack.isEmpty()) {
                found = true;
                player.getInventory().placeItemBackInInventory(stack);
            }
        }
        if (found) {
            player.displayClientMessage(Component.translatable("zahnmark.register.drawer").withStyle(ChatFormatting.RED), false);
        }
    }

    public static void sync(ServerPlayer player, CashRegisterBlockEntity register, String messageKey, boolean open) {
        String shop = Bank.get(player.server).find(register.iban()).map(Account::name).orElse("");
        PacketDistributor.sendToPlayer(player, new RegisterStatePayload(register.getBlockPos(),
                register.isOwner(player.getUUID()), register.iban(), shop, register.positions(), messageKey, open));
    }
}
