package de.lyserra.zahnmark.commerce;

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
                if (!account.canUse(player.getUUID())) {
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
        Result result;
        if (byCard) {
            CardData card = heldCard(player);
            result = card == null ? Result.NO_CARD
                    : ledger.payByCard(card.iban(), card.id(), request.text(), shop.iban(), name, total, "",
                    Transaction.Type.CARD, now);
        } else {
            result = payCash(ledger, player, shop, total, name, now);
        }
        if (result.ok()) {
            ItemStack receipt = new ItemStack(ZmItems.RECEIPT.get());
            receipt.set(ZmDataComponents.RECEIPT, new ReceiptData(shop.name(), shop.iban(), positions, now, byCard));
            player.getInventory().placeItemBackInInventory(receipt);
            register.clearPositions();
        }
        return result;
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

    /** Takes the customer's smallest coins first until the price is covered and hands back the change. */
    private static Result payCash(Ledger ledger, ServerPlayer player, Account shop, long total, String name, long now) {
        Inventory inventory = player.getInventory();
        List<Integer> coinSlots = new ArrayList<>();
        long available = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            long worth = Currency.legalValue(player.server, inventory.getItem(slot));
            if (worth > 0) {
                coinSlots.add(slot);
                available = Math.addExact(available, worth);
            }
        }
        if (available < total) {
            return Result.INSUFFICIENT_FUNDS;
        }
        Result check = ledger.checkCredit(shop.iban(), total);
        if (!check.ok()) {
            return check;
        }
        coinSlots.sort(Comparator.comparingLong(slot ->
                Currency.denomination(inventory.getItem(slot)).orElseThrow().value()));
        long taken = 0;
        for (int slot : coinSlots) {
            if (taken >= total) {
                break;
            }
            ItemStack stack = inventory.getItem(slot);
            long each = Currency.denomination(stack).orElseThrow().value();
            int count = (int) Math.min(stack.getCount(), (total - taken + each - 1) / each);
            stack.shrink(count);
            taken += each * count;
        }
        Result result = ledger.credit(shop.iban(), name, total, "", Transaction.Type.SALE, now);
        BankActions.payOut(player, result.ok() ? taken - total : taken);
        return result;
    }

    public static void sync(ServerPlayer player, CashRegisterBlockEntity register, String messageKey, boolean open) {
        String shop = Bank.get(player.server).find(register.iban()).map(Account::name).orElse("");
        PacketDistributor.sendToPlayer(player, new RegisterStatePayload(register.getBlockPos(),
                register.isOwner(player.getUUID()), register.iban(), shop, register.positions(), messageKey, open));
    }
}
