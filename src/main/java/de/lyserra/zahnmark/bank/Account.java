package de.lyserra.zahnmark.bank;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** State of one account. Only {@link Ledger} changes it. */
public final class Account {
    final String iban;
    final UUID owner;
    String ownerName;
    String name;
    long balance;
    final Map<UUID, String> members = new LinkedHashMap<>();
    final Map<UUID, Card> cards = new LinkedHashMap<>();
    final Deque<Transaction> history = new ArrayDeque<>();

    Account(String iban, UUID owner, String ownerName, String name) {
        this.iban = iban;
        this.owner = owner;
        this.ownerName = ownerName;
        this.name = name;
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

    public boolean canUse(UUID player) {
        return owner.equals(player) || members.containsKey(player);
    }
}
