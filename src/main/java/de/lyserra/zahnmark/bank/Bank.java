package de.lyserra.zahnmark.bank;

import com.mojang.logging.LogUtils;
import de.lyserra.zahnmark.config.ZmConfig;
import java.security.SecureRandom;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.Logger;

/** Stores the ledger with the overworld. */
public final class Bank extends SavedData {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NAME = "zahnmark_bank";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_PLAYER_NAME = 32;

    private final Ledger ledger = new Ledger(() -> ZmConfig.HISTORY_SIZE.get(), this::setDirty);

    public static RandomGenerator random() {
        return RANDOM;
    }

    Ledger ledger() {
        return ledger;
    }

    public static Ledger get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(Bank::new, Bank::load), NAME).ledger;
    }

    static Bank load(CompoundTag tag, HolderLookup.Provider registries) {
        Bank bank = new Bank();
        bank.ledger.lastPayDay = tag.contains("lastPayDay") ? tag.getLong("lastPayDay") : -1;
        for (Tag raw : tag.getList("accounts", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            String iban = entry.getString("iban");
            if (!Iban.isValid(iban) || !entry.hasUUID("owner")) {
                LOGGER.warn("Skipping malformed account entry: {}", iban);
                continue;
            }
            Account account = new Account(iban, entry.getUUID("owner"),
                    Ledger.clip(entry.getString("ownerName"), MAX_PLAYER_NAME),
                    Ledger.clip(entry.getString("name"), Ledger.MAX_NAME_LENGTH));
            account.balance = Math.max(0, entry.getLong("balance"));
            account.kind = Account.Kind.byName(entry.getString("kind"));
            for (Tag rawMember : entry.getList("members", Tag.TAG_COMPOUND)) {
                CompoundTag member = (CompoundTag) rawMember;
                if (member.hasUUID("id")) {
                    UUID id = member.getUUID("id");
                    account.members.put(id, Ledger.clip(member.getString("name"), MAX_PLAYER_NAME));
                    if (account.kind == Account.Kind.COMPANY) {
                        account.rights.put(id, member.getInt("rights") & Account.ALL_RIGHTS);
                        account.wages.put(id, Math.clamp(member.getLong("wage"), 0, Ledger.MAX_WAGE));
                        account.owed.put(id, Math.max(0, member.getLong("owed")));
                    }
                }
            }
            for (Tag rawCard : entry.getList("cards", Tag.TAG_COMPOUND)) {
                CompoundTag saved = (CompoundTag) rawCard;
                if (saved.hasUUID("id")) {
                    UUID id = saved.getUUID("id");
                    Account.Card card = new Account.Card(id, saved.getString("salt"), saved.getString("pin"));
                    card.failedAttempts = saved.getInt("failed");
                    card.locked = saved.getBoolean("locked");
                    account.cards.put(id, card);
                }
            }
            for (Tag rawLine : entry.getList("history", Tag.TAG_COMPOUND)) {
                CompoundTag line = (CompoundTag) rawLine;
                account.history.addLast(new Transaction(line.getLong("time"),
                        Transaction.Type.byName(line.getString("type")), line.getLong("amount"),
                        Ledger.clip(line.getString("counterparty"), Iban.LENGTH),
                        Ledger.clip(line.getString("actor"), MAX_PLAYER_NAME),
                        Ledger.clip(line.getString("note"), Ledger.MAX_NOTE_LENGTH)));
            }
            bank.ledger.accounts.put(iban, account);
        }
        return bank;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag accounts = new ListTag();
        for (Account account : ledger.accounts.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("iban", account.iban);
            entry.putUUID("owner", account.owner);
            entry.putString("ownerName", account.ownerName);
            entry.putString("name", account.name);
            entry.putLong("balance", account.balance);
            entry.putString("kind", account.kind.name());
            ListTag members = new ListTag();
            account.members.forEach((id, name) -> {
                CompoundTag member = new CompoundTag();
                member.putUUID("id", id);
                member.putString("name", name);
                member.putInt("rights", account.rights(id));
                member.putLong("wage", account.wage(id));
                member.putLong("owed", account.owed(id));
                members.add(member);
            });
            entry.put("members", members);
            ListTag cards = new ListTag();
            for (Account.Card card : account.cards.values()) {
                CompoundTag saved = new CompoundTag();
                saved.putUUID("id", card.id);
                saved.putString("salt", card.salt);
                saved.putString("pin", card.pinHash);
                saved.putInt("failed", card.failedAttempts);
                saved.putBoolean("locked", card.locked);
                cards.add(saved);
            }
            entry.put("cards", cards);
            ListTag history = new ListTag();
            for (Transaction transaction : account.history) {
                CompoundTag line = new CompoundTag();
                line.putLong("time", transaction.time());
                line.putString("type", transaction.type().name());
                line.putLong("amount", transaction.amount());
                line.putString("counterparty", transaction.counterparty());
                line.putString("actor", transaction.actor());
                line.putString("note", transaction.note());
                history.add(line);
            }
            entry.put("history", history);
            accounts.add(entry);
        }
        tag.put("accounts", accounts);
        tag.putLong("lastPayDay", ledger.lastPayDay);
        return tag;
    }
}
