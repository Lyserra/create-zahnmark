package de.lyserra.zahnmark.bank;

import de.lyserra.zahnmark.config.ZmConfig;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.AccountView;
import de.lyserra.zahnmark.network.BankActionPayload;
import de.lyserra.zahnmark.network.BankStatePayload;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Carries out what a player asks for at a bank counter. Every request is checked here again. */
public final class BankActions {
    private static final int HISTORY_SHOWN = 30;
    private static final int MAX_ACCOUNTS_SHOWN = 64;

    private BankActions() {
    }

    public static void handle(BankActionPayload request, ServerPlayer player) {
        if (!(player.containerMenu instanceof BankMenu menu) || !menu.stillValid(player) || !Throttle.allow(player)) {
            return;
        }
        Ledger ledger = Bank.get(player.server);
        UUID id = player.getUUID();
        String name = player.getGameProfile().getName();
        long now = System.currentTimeMillis();
        String iban = request.iban();
        Result result = switch (request.action()) {
            case REFRESH -> null;
            case OPEN -> ledger.open(id, name, request.text(), ZmConfig.MAX_ACCOUNTS.get(), Bank.random()).result();
            case CLOSE -> ledger.close(iban, id);
            case DEPOSIT -> deposit(ledger, menu.deposit(), player, iban, now);
            case WITHDRAW -> withdraw(ledger, player, iban, request.amount(), now);
            case TRANSFER -> ledger.transfer(iban, request.text(), id, name, request.amount(), request.extra(),
                    Transaction.Type.TRANSFER, now);
            case ADD_MEMBER -> {
                ServerPlayer member = player.server.getPlayerList().getPlayerByName(request.text().strip());
                yield member == null ? Result.UNKNOWN_PLAYER
                        : ledger.addMember(iban, id, member.getUUID(), member.getGameProfile().getName());
            }
            case LEAVE -> ledger.removeMember(iban, id, id);
            case REMOVE_MEMBER -> ledger.find(iban).filter(account -> account.isOwner(id)).isEmpty() ? Result.NOT_OWNER
                    : ledger.find(iban).flatMap(account -> account.members().entrySet().stream()
                            .filter(entry -> entry.getValue().equalsIgnoreCase(request.text().strip()))
                            .map(Map.Entry::getKey).findFirst())
                    .map(member -> ledger.removeMember(iban, id, member))
                    .orElse(Result.NOT_A_MEMBER);
            case ISSUE_CARD -> issueCard(ledger, player, iban, request.text());
            case LOCK_CARD, UNLOCK_CARD, REMOVE_CARD -> {
                UUID card;
                try {
                    card = UUID.fromString(request.text());
                } catch (IllegalArgumentException e) {
                    yield Result.NO_CARD;
                }
                yield request.action() == BankActionPayload.Action.REMOVE_CARD
                        ? ledger.removeCard(iban, id, card)
                        : ledger.setCardLocked(iban, id, card, request.action() == BankActionPayload.Action.LOCK_CARD);
            }
        };
        sync(player, result);
    }

    private static Result deposit(Ledger ledger, Container coins, ServerPlayer player, String iban, long now) {
        long value = 0;
        List<Integer> accepted = new ArrayList<>();
        for (int slot = 0; slot < coins.getContainerSize(); slot++) {
            long worth = Currency.legalValue(player.server, coins.getItem(slot));
            if (worth > 0) {
                value += worth;
                accepted.add(slot);
            }
        }
        if (value == 0) {
            return Result.NOTHING_TO_DEPOSIT;
        }
        Result check = ledger.checkDeposit(iban, player.getUUID(), value);
        if (!check.ok()) {
            return check;
        }
        accepted.forEach(slot -> coins.setItem(slot, ItemStack.EMPTY));
        return ledger.deposit(iban, player.getUUID(), player.getGameProfile().getName(), value, now);
    }

    private static Result withdraw(Ledger ledger, ServerPlayer player, String iban, long amount, long now) {
        if (amount > ZmConfig.MAX_WITHDRAWAL.get()) {
            return Result.INVALID_AMOUNT;
        }
        Result result = ledger.withdraw(iban, player.getUUID(), player.getGameProfile().getName(), amount, now);
        if (result.ok()) {
            payOut(player, amount);
        }
        return result;
    }

    public static void payOut(ServerPlayer player, long amount) {
        Money.breakdown(amount).forEach((denomination, count) -> {
            long left = count;
            while (left > 0) {
                ItemStack stack = Currency.circulating(denomination, 1);
                int size = (int) Math.min(left, stack.getMaxStackSize());
                stack.setCount(size);
                left -= size;
                player.getInventory().placeItemBackInInventory(stack);
            }
        });
    }

    private static Result issueCard(Ledger ledger, ServerPlayer player, String iban, String pin) {
        Result check = ledger.checkIssueCard(iban, player.getUUID(), pin);
        if (!check.ok()) {
            return check;
        }
        Inventory inventory = player.getInventory();
        int blank = -1;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(ZmItems.BLANK_CARD.get())) {
                blank = slot;
                break;
            }
        }
        if (blank < 0) {
            return Result.NO_BLANK_CARD;
        }
        Ledger.Issued issued = ledger.issueCard(iban, player.getUUID(), pin, Bank.random());
        if (!issued.result().ok()) {
            return issued.result();
        }
        inventory.getItem(blank).shrink(1);
        ItemStack card = new ItemStack(ZmItems.BANK_CARD.get());
        card.set(ZmDataComponents.CARD, new CardData(Iban.normalize(iban), issued.card()));
        inventory.placeItemBackInInventory(card);
        return Result.OK;
    }

    public static void sync(ServerPlayer player, Result result) {
        List<AccountView> views = new ArrayList<>();
        for (Account account : Bank.get(player.server).accountsOf(player.getUUID())) {
            if (views.size() >= MAX_ACCOUNTS_SHOWN) {
                break;
            }
            boolean owner = account.isOwner(player.getUUID());
            views.add(new AccountView(account.iban(), account.name(), account.ownerName(), owner, account.balance(),
                    List.copyOf(account.members().values()),
                    owner ? account.cards().stream().map(card -> new AccountView.Card(card.id(), card.locked())).toList()
                            : List.of(),
                    account.history().stream().limit(HISTORY_SHOWN).toList()));
        }
        PacketDistributor.sendToPlayer(player, new BankStatePayload(views, result == null ? "" : result.translationKey()));
    }
}
