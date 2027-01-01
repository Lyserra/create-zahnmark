package de.lyserra.zahnmark.bank;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** State of one account. Only {@link Ledger} changes it. */
public final class Account {
    public static final int COLLECT = 1;
    public static final int WITHDRAW = 2;
    public static final int MANAGE = 4;
    public static final int ALL_RIGHTS = COLLECT | WITHDRAW | MANAGE;

    final String iban;
    final UUID owner;
    String ownerName;
    String name;
    long balance;
    final Map<UUID, Integer> rights = new HashMap<>();
    final Map<UUID, Long> wages = new HashMap<>();
    final Map<UUID, Long> owed = new HashMap<>();
    Kind kind = Kind.PRIVATE;
    final Map<UUID, String> members = new LinkedHashMap<>();
    final Map<UUID, Card> cards = new LinkedHashMap<>();
    final Deque<Transaction> history = new ArrayDeque<>();

    Account(String iban, UUID owner, String ownerName, String name) {
        this.iban = iban;
        this.owner = owner;
        this.ownerName = ownerName;
        this.name = name;
    }

    /** Private accounts count towards a player's limit. City and company accounts are opened by other means. */
    public enum Kind {
        PRIVATE, CITY, COMPANY;

        static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.name().equals(name)) {
                    return kind;
                }
            }
            return PRIVATE;
        }
    }

    public Kind kind() {
        return kind;
    }

    public static final class Card {
        final UUID id;
        final String salt;
        final String pinHash;
        int failedAttempts;
        boolean locked;

        Card(UUID id, String salt, String pinHash) {
            this.id = id;
            this.salt = salt;
            this.pinHash = pinHash;
        }

        public UUID id() {
            return id;
        }

        public boolean locked() {
            return locked;
        }
    }

    public String iban() {
        return iban;
    }

    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    public String name() {
        return name;
    }

    public long balance() {
        return balance;
    }

    public Map<UUID, String> members() {
        return Collections.unmodifiableMap(members);
    }

    public Collection<Card> cards() {
        return Collections.unmodifiableCollection(cards.values());
    }

    public Collection<Transaction> history() {
        return Collections.unmodifiableCollection(history);
    }

    public boolean isOwner(UUID player) {
        return owner.equals(player);
    }

    /** Named on the account in any role. What they may do there depends on {@link #canCollect} and the rest. */
    public boolean canUse(UUID player) {
        return owner.equals(player) || members.containsKey(player);
    }

    private boolean has(UUID player, int right) {
        return owner.equals(player)
                || (members.containsKey(player) && (kind != Kind.COMPANY || (rights(player) & right) != 0));
    }

    /** May take money in for the account: pay in, and name it on registers, coin slots and invoices. */
    public boolean canCollect(UUID player) {
        return has(player, COLLECT);
    }

    /** May move money out: withdraw, transfer, write checks. */
    public boolean canWithdraw(UUID player) {
        return has(player, WITHDRAW);
    }

    /** May hire and dismiss. On anything but a company account that is the owner alone. */
    public boolean canManage(UUID player) {
        return owner.equals(player) || (kind == Kind.COMPANY && has(player, MANAGE));
    }

    public int rights(UUID player) {
        return rights.getOrDefault(player, 0);
    }

    public long wage(UUID player) {
        return wages.getOrDefault(player, 0L);
    }

    public long owed(UUID player) {
        return owed.getOrDefault(player, 0L);
    }
}
