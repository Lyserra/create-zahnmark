package de.lyserra.zahnmark.bank;

import de.lyserra.zahnmark.config.ZmConfig;
import de.lyserra.zahnmark.check.CheckActions;
import de.lyserra.zahnmark.colony.CityAccounts;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.note.NoteItem;
import de.lyserra.zahnmark.note.NoteValue;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.LinkedHashMap;
import java.util.Optional;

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
    private static final long MAX_NOTE_WITHDRAWAL = 64 * NoteValue.HUNDRED.value();

    private static final int HISTORY_SHOWN = 30;
    private static final int MAX_ACCOUNTS_SHOWN = 64;

    private BankActions() {
    }

    public static void handle(BankActionPayload request, ServerPlayer player) {
        if (!(player.containerMenu instanceof BankMenu menu) || !menu.stillValid(player) || !Throttle.allow(player)) {
            return;
        }
        CityAccounts.refresh(player.server);
        Ledger ledger = Bank.get(player.server);
        UUID id = player.getUUID();
        String name = player.getGameProfile().getName();
        long now = System.currentTimeMillis();
        String iban = request.iban();
        Result result = switch (request.action()) {
            case REFRESH -> null;
            case OPEN -> ledger.open(id, name, request.text(), ZmConfig.MAX_ACCOUNTS.get(), Bank.random()).result();
            case OPEN_COMPANY -> ledger.open(id, name, request.text(), Account.Kind.COMPANY,
                    ZmConfig.MAX_COMPANIES.get(), Bank.random()).result();
            case SET_RIGHTS -> member(ledger, iban, request.text())
                    .map(member -> ledger.setRights(iban, id, member, (int) request.amount())).orElse(Result.NOT_A_MEMBER);
            case SET_WAGE -> member(ledger, iban, request.text())
                    .map(member -> ledger.setWage(iban, id, member, request.amount())).orElse(Result.NOT_A_MEMBER);
            case CLOSE -> ledger.close(iban, id);
            case DEPOSIT -> deposit(ledger, menu, player, iban, now);
            case WITHDRAW -> withdraw(ledger, player, iban, request.amount(), now);
            case WITHDRAW_NOTES -> withdrawNotes(ledger, menu, player, iban, request.amount(), now);
            case TRANSFER -> ledger.transfer(iban, request.text(), id, name, request.amount(), request.extra(),
                    Transaction.Type.TRANSFER, now);
            case ADD_MEMBER -> {
                ServerPlayer member = player.server.getPlayerList().getPlayerByName(request.text().strip());
                yield member == null ? Result.UNKNOWN_PLAYER
                        : ledger.addMember(iban, id, member.getUUID(), member.getGameProfile().getName());
            }
            case LEAVE -> ledger.removeMember(iban, id, id);
            case REMOVE_MEMBER -> ledger.find(iban).filter(account -> account.canManage(id)).isEmpty() ? Result.NOT_OWNER
                    : member(ledger, iban, request.text())
                    .map(member -> ledger.removeMember(iban, id, member)).orElse(Result.NOT_A_MEMBER);
            case ISSUE_CARD -> issueCard(ledger, player, iban, request.text());
            case ISSUE_CHECKBOOK -> CheckActions.issueBook(ledger, player, iban);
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

    static Result deposit(Ledger ledger, BankMenu menu, ServerPlayer player, String iban, long now) {
        Container money = menu.deposit();
        Optional<UUID> city = menu.mint(player.level()).filter(id -> MintRegistry.get(player.server).byId(id).isPresent());
        long value = 0;
        List<Integer> accepted = new ArrayList<>();
        for (int slot = 0; slot < money.getContainerSize(); slot++) {
            ItemStack stack = money.getItem(slot);
            long worth = stack.getItem() instanceof NoteItem && city.isEmpty() ? 0 : Currency.legalValue(player.server, stack);
            if (worth > 0) {
                value = Math.addExact(value, worth);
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
        for (int slot : accepted) {
            ItemStack stack = money.getItem(slot);
            if (stack.getItem() instanceof NoteItem note) {
                MintRegistry.get(player.server).changeStock(city.get(), stockKey(stack.get(ZmDataComponents.NOTE_SEAL), note.value()),
                        stack.getCount());
            }
            money.setItem(slot, ItemStack.EMPTY);
        }
        return ledger.deposit(iban, player.getUUID(), player.getGameProfile().getName(), value, now);
    }

    private static String stockKey(UUID issuer, NoteValue value) {
        return issuer + ":" + value.name();
    }

    /**
     * Pays out in notes the counter's city has in stock, largest first. Every note handed out was paid in
     * before, so its backing still sits in the mint office of the city that sealed it.
     */
    static Result withdrawNotes(Ledger ledger, BankMenu menu, ServerPlayer player, String iban, long amount, long now) {
        MintRegistry registry = MintRegistry.get(player.server);
        Optional<UUID> city = menu.mint(player.level()).filter(id -> registry.byId(id).isPresent());
        if (city.isEmpty()) {
            return Result.NOT_LINKED;
        }
        if (amount <= 0 || amount > MAX_NOTE_WITHDRAWAL) {
            return Result.INVALID_AMOUNT;
        }
        Map<String, Integer> plan = new LinkedHashMap<>();
        long left = amount;
        NoteValue[] values = NoteValue.values();
        for (int i = values.length - 1; i >= 0 && left > 0; i--) {
            for (Map.Entry<String, Integer> entry : registry.treasury(city.get()).noteStock().entrySet()) {
                if (entry.getKey().endsWith(":" + values[i].name()) && left >= values[i].value()) {
                    int count = (int) Math.min(entry.getValue(), left / values[i].value());
                    plan.put(entry.getKey(), count);
                    left -= count * values[i].value();
                }
            }
        }
        if (left != 0) {
            return Result.NO_NOTES;
        }
        Result result = ledger.withdraw(iban, player.getUUID(), player.getGameProfile().getName(), amount, now);
        if (!result.ok()) {
            return result;
        }
        plan.forEach((key, count) -> {
            String[] parts = key.split(":");
            registry.changeStock(city.get(), key, -count);
            NoteValue value = NoteValue.valueOf(parts[1]);
            for (int rest = count; rest > 0; rest -= 64) {
                player.getInventory().placeItemBackInInventory(
                        NoteItem.sealed(value, UUID.fromString(parts[0]), null, Math.min(64, rest)));
            }
        });
        return result;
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

    private static Optional<UUID> member(Ledger ledger, String iban, String name) {
        return ledger.find(iban).flatMap(account -> account.members().entrySet().stream()
                .filter(entry -> entry.getValue().equalsIgnoreCase(name.strip()))
                .map(Map.Entry::getKey).findFirst());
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
                    account.history().stream().limit(HISTORY_SHOWN).toList(),
                    account.kind() == Account.Kind.COMPANY, account.canManage(player.getUUID()),
                    account.kind() != Account.Kind.COMPANY || !account.canManage(player.getUUID()) ? List.of()
                            : account.members().entrySet().stream().map(entry -> new AccountView.Staff(entry.getValue(),
                            account.rights(entry.getKey()), account.wage(entry.getKey()), account.owed(entry.getKey()))).toList()));
        }
        PacketDistributor.sendToPlayer(player, new BankStatePayload(views, result == null ? "" : result.translationKey()));
    }
}
