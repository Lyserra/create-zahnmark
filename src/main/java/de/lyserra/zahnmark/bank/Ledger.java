package de.lyserra.zahnmark.bank;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntSupplier;
import java.util.random.RandomGenerator;

/** All accounts and every rule for moving money between them. Knows nothing about the game. */
public final class Ledger {
    public static final int MAX_NAME_LENGTH = 24;
    public static final int MAX_NOTE_LENGTH = 48;
    public static final int MAX_MEMBERS = 16;
    public static final int MAX_CARDS = 8;
    public static final int PIN_LENGTH = 4;
    public static final int PIN_ATTEMPTS = 3;
    public static final long MAX_WAGE = 1_000_000L;
    private static final long MAX_OWED = 1_000_000_000L;

    final Map<String, Account> accounts = new LinkedHashMap<>();
    long lastPayDay = -1;
    private final IntSupplier historySize;
    private final Runnable onChange;

    public Ledger(IntSupplier historySize, Runnable onChange) {
        this.historySize = historySize;
        this.onChange = onChange;
    }

    public record Opened(Result result, Account account) {
    }

    public record Issued(Result result, UUID card) {
    }

    public Optional<Account> find(String iban) {
        return Optional.ofNullable(accounts.get(Iban.normalize(iban)));
    }

    public Collection<Account> all() {
        return Collections.unmodifiableCollection(accounts.values());
    }

    public List<Account> accountsOf(UUID player) {
        List<Account> result = new ArrayList<>();
        for (Account account : accounts.values()) {
            if (account.canUse(player)) {
                result.add(account);
            }
        }
        return result;
    }

    public Opened open(UUID owner, String ownerName, String name, int limit, RandomGenerator random) {
        String cleaned = clean(name);
        if (cleaned.isEmpty() || cleaned.length() > MAX_NAME_LENGTH) {
            return new Opened(Result.INVALID_NAME, null);
        }
        return open(owner, ownerName, cleaned, Account.Kind.PRIVATE, limit, random);
    }

    /** Opens an account of the given kind. Only accounts of the same kind count towards the limit. */
    public Opened open(UUID owner, String ownerName, String name, Account.Kind kind, int limit, RandomGenerator random) {
        String cleaned = clip(name, MAX_NAME_LENGTH);
        if (cleaned.isEmpty()) {
            return new Opened(Result.INVALID_NAME, null);
        }
        long owned = accounts.values().stream()
                .filter(account -> account.kind == kind && account.isOwner(owner)).count();
        if (owned >= limit) {
            return new Opened(Result.LIMIT_REACHED, null);
        }
        String iban = null;
        for (int attempt = 0; attempt < 1000 && iban == null; attempt++) {
            String candidate = Iban.random(random);
            if (!accounts.containsKey(candidate)) {
                iban = candidate;
            }
        }
        if (iban == null) {
            return new Opened(Result.LIMIT_REACHED, null);
        }
        Account account = new Account(iban, owner, ownerName, cleaned);
        account.kind = kind;
        accounts.put(iban, account);
        onChange.run();
        return new Opened(Result.OK, account);
    }

    public Result close(String iban, UUID actor) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.isOwner(actor)) {
            return Result.NOT_OWNER;
        }
        if (account.kind == Account.Kind.CITY) {
            return Result.NO_ACCESS;
        }
        if (account.balance != 0) {
            return Result.NOT_EMPTY;
        }
        accounts.remove(account.iban);
        onChange.run();
        return Result.OK;
    }

    public Result checkDeposit(String iban, UUID actor, long amount) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.canCollect(actor)) {
            return Result.NO_ACCESS;
        }
        return amount <= 0 || Long.MAX_VALUE - account.balance < amount ? Result.INVALID_AMOUNT : Result.OK;
    }

    public Result deposit(String iban, UUID actor, String actorName, long amount, long now) {
        Result check = checkDeposit(iban, actor, amount);
        if (!check.ok()) {
            return check;
        }
        Account account = find(iban).orElseThrow();
        account.balance += amount;
        record(account, new Transaction(now, Transaction.Type.DEPOSIT, amount, "", actorName, ""));
        onChange.run();
        return Result.OK;
    }

    public Result withdraw(String iban, UUID actor, String actorName, long amount, long now) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.canWithdraw(actor)) {
            return Result.NO_ACCESS;
        }
        if (amount <= 0) {
            return Result.INVALID_AMOUNT;
        }
        if (account.balance < amount) {
            return Result.INSUFFICIENT_FUNDS;
        }
        account.balance -= amount;
        record(account, new Transaction(now, Transaction.Type.WITHDRAWAL, -amount, "", actorName, ""));
        onChange.run();
        return Result.OK;
    }

    public Result transfer(String from, String to, UUID actor, String actorName, long amount, String note,
                           Transaction.Type type, long now) {
        Account source = find(from).orElse(null);
        if (source == null) {
            return Result.NO_ACCOUNT;
        }
        if (!source.canWithdraw(actor)) {
            return Result.NO_ACCESS;
        }
        return move(source, to, actorName, amount, note, type, now);
    }

    public Result checkCredit(String to, long amount) {
        Account target = find(to).orElse(null);
        if (target == null) {
            return Result.NO_ACCOUNT;
        }
        return amount <= 0 || Long.MAX_VALUE - target.balance < amount ? Result.INVALID_AMOUNT : Result.OK;
    }

    /** Credits money that was handed over in cash, for example at a register. */
    public Result credit(String to, String actorName, long amount, String note, Transaction.Type type, long now) {
        Account target = find(to).orElse(null);
        if (target == null) {
            return Result.NO_ACCOUNT;
        }
        if (amount <= 0 || Long.MAX_VALUE - target.balance < amount) {
            return Result.INVALID_AMOUNT;
        }
        target.balance += amount;
        record(target, new Transaction(now, type, amount, "", actorName, clip(note)));
        onChange.run();
        return Result.OK;
    }

    /** Takes money out of an account on the strength of a claim the bank itself has checked, such as a signed check. */
    public Result debit(String from, String actorName, long amount, String note, Transaction.Type type, long now) {
        Account source = find(from).orElse(null);
        if (source == null) {
            return Result.NO_ACCOUNT;
        }
        if (amount <= 0) {
            return Result.INVALID_AMOUNT;
        }
        if (source.balance < amount) {
            return Result.INSUFFICIENT_FUNDS;
        }
        source.balance -= amount;
        record(source, new Transaction(now, type, -amount, "", actorName, clip(note)));
        onChange.run();
        return Result.OK;
    }

    /** Moves money between accounts on the strength of a claim the bank itself has checked. */
    public Result collect(String from, String to, String actorName, long amount, String note, Transaction.Type type,
                          long now) {
        Account source = find(from).orElse(null);
        return source == null ? Result.NO_ACCOUNT : move(source, to, actorName, amount, note, type, now);
    }

    /** Replaces who besides the owner may use an account whose members follow from an office, not from invitations. */
    public void setMembers(String iban, Map<UUID, String> members) {
        Account account = find(iban).orElse(null);
        if (account != null && !account.members.equals(members)) {
            account.members.clear();
            account.members.putAll(members);
            onChange.run();
        }
    }

    private Result move(Account source, String to, String actorName, long amount, String note,
                        Transaction.Type type, long now) {
        if (amount <= 0) {
            return Result.INVALID_AMOUNT;
        }
        if (source.balance < amount) {
            return Result.INSUFFICIENT_FUNDS;
        }
        Account target = find(to).orElse(null);
        if (target == null) {
            return Result.NO_ACCOUNT;
        }
        if (source == target) {
            return Result.SAME_ACCOUNT;
        }
        if (Long.MAX_VALUE - target.balance < amount) {
            return Result.INVALID_AMOUNT;
        }
        String text = clip(note);
        source.balance -= amount;
        target.balance += amount;
        record(source, new Transaction(now, type, -amount, target.iban, actorName, text));
        record(target, new Transaction(now, type, amount, source.iban, actorName, text));
        onChange.run();
        return Result.OK;
    }

    public Result addMember(String iban, UUID actor, UUID member, String memberName) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.canManage(actor) || account.kind == Account.Kind.CITY) {
            return Result.NOT_OWNER;
        }
        if (account.canUse(member)) {
            return Result.ALREADY_MEMBER;
        }
        if (account.members.size() >= MAX_MEMBERS) {
            return Result.LIMIT_REACHED;
        }
        account.members.put(member, memberName);
        if (account.kind == Account.Kind.COMPANY) {
            account.rights.put(member, Account.COLLECT);
        }
        onChange.run();
        return Result.OK;
    }

    public Result removeMember(String iban, UUID actor, UUID member) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        boolean leaving = actor.equals(member) && account.members.containsKey(member);
        boolean dismissing = account.canManage(actor) && (account.isOwner(actor) || !account.canManage(member));
        if (account.kind == Account.Kind.CITY || (!leaving && !dismissing)) {
            return Result.NOT_OWNER;
        }
        if (!account.members.containsKey(member)) {
            return Result.NOT_A_MEMBER;
        }
        payOwed(account, member, System.currentTimeMillis());
        if (!leaving && account.owed(member) > 0) {
            return Result.INSUFFICIENT_FUNDS;
        }
        account.members.remove(member);
        account.rights.remove(member);
        account.wages.remove(member);
        account.owed.remove(member);
        onChange.run();
        return Result.OK;
    }

    /** Sets what an employee may do. Only the boss can make someone a manager or change a manager's rights. */
    public Result setRights(String iban, UUID actor, UUID member, int rights) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (account.kind != Account.Kind.COMPANY || !account.canManage(actor)) {
            return Result.NOT_OWNER;
        }
        if (!account.members.containsKey(member)) {
            return Result.NOT_A_MEMBER;
        }
        int cleaned = rights & Account.ALL_RIGHTS;
        boolean touchesManagement = ((cleaned | account.rights(member)) & Account.MANAGE) != 0;
        boolean grantsBeyondOwn = (cleaned & ~account.rights(member) & ~account.rights(actor)) != 0;
        if ((touchesManagement || grantsBeyondOwn) && !account.isOwner(actor)) {
            return Result.NOT_OWNER;
        }
        account.rights.put(member, cleaned);
        onChange.run();
        return Result.OK;
    }

    /** Sets what an employee earns per day. Only the boss decides that. */
    public Result setWage(String iban, UUID actor, UUID member, long wage) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (account.kind != Account.Kind.COMPANY || !account.isOwner(actor)) {
            return Result.NOT_OWNER;
        }
        if (!account.members.containsKey(member)) {
            return Result.NOT_A_MEMBER;
        }
        if (wage < 0 || wage > MAX_WAGE) {
            return Result.INVALID_AMOUNT;
        }
        account.wages.put(member, wage);
        onChange.run();
        return Result.OK;
    }

    /**
     * Pays wages. On each new day every employee is owed another day's wage; whatever is owed is paid into
     * their first private account as far as the company's money reaches, and the rest stays owed.
     */
    public void runPayroll(long day, long now) {
        boolean newDay = lastPayDay >= 0 && day > lastPayDay;
        if (day != lastPayDay) {
            lastPayDay = day;
            onChange.run();
        }
        for (Account company : List.copyOf(accounts.values())) {
            if (company.kind != Account.Kind.COMPANY) {
                continue;
            }
            for (UUID employee : List.copyOf(company.members.keySet())) {
                long wage = company.wage(employee);
                if (newDay && wage > 0) {
                    company.owed.put(employee, Math.min(MAX_OWED, company.owed(employee) + wage));
                    onChange.run();
                }
                payOwed(company, employee, now);
            }
        }
    }

    private void payOwed(Account company, UUID employee, long now) {
        long pay = Math.min(company.owed(employee), company.balance);
        Account target = pay <= 0 ? null : accounts.values().stream()
                .filter(account -> account.kind == Account.Kind.PRIVATE && account.isOwner(employee))
                .findFirst().orElse(null);
        if (target != null && move(company, target.iban, company.name, pay, "", Transaction.Type.WAGE, now).ok()) {
            company.owed.put(employee, company.owed(employee) - pay);
        }
    }

    public Result checkIssueCard(String iban, UUID actor, String pin) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.isOwner(actor)) {
            return Result.NOT_OWNER;
        }
        if (!isPin(pin)) {
            return Result.INVALID_PIN;
        }
        return account.cards.size() >= MAX_CARDS ? Result.LIMIT_REACHED : Result.OK;
    }

    public Issued issueCard(String iban, UUID actor, String pin, RandomGenerator random) {
        Result check = checkIssueCard(iban, actor, pin);
        if (!check.ok()) {
            return new Issued(check, null);
        }
        Account account = find(iban).orElseThrow();
        byte[] saltBytes = new byte[16];
        random.nextBytes(saltBytes);
        String salt = HexFormat.of().formatHex(saltBytes);
        UUID id = new UUID(random.nextLong(), random.nextLong());
        account.cards.put(id, new Account.Card(id, salt, hash(salt, pin)));
        onChange.run();
        return new Issued(Result.OK, id);
    }

    /** Locking is open to the owner only; unlocking also forgives earlier wrong PINs. */
    public Result setCardLocked(String iban, UUID actor, UUID cardId, boolean locked) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.isOwner(actor)) {
            return Result.NOT_OWNER;
        }
        Account.Card card = account.cards.get(cardId);
        if (card == null) {
            return Result.NO_CARD;
        }
        card.locked = locked;
        card.failedAttempts = 0;
        onChange.run();
        return Result.OK;
    }

    public Result removeCard(String iban, UUID actor, UUID cardId) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.isOwner(actor)) {
            return Result.NOT_OWNER;
        }
        if (account.cards.remove(cardId) == null) {
            return Result.NO_CARD;
        }
        onChange.run();
        return Result.OK;
    }

    /** Pays with a card. Whoever holds card and PIN may pay; three wrong PINs lock the card. */
    public Result payByCard(String iban, UUID cardId, String pin, String to, String actorName, long amount,
                            String note, Transaction.Type type, long now) {
        Account account = find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        Account.Card card = account.cards.get(cardId);
        if (card == null) {
            return Result.NO_CARD;
        }
        if (card.locked) {
            return Result.CARD_LOCKED;
        }
        if (!isPin(pin) || !MessageDigest.isEqual(hash(card.salt, pin).getBytes(StandardCharsets.UTF_8),
                card.pinHash.getBytes(StandardCharsets.UTF_8))) {
            card.failedAttempts++;
            if (card.failedAttempts >= PIN_ATTEMPTS) {
                card.locked = true;
            }
            onChange.run();
            return card.locked ? Result.CARD_LOCKED : Result.WRONG_PIN;
        }
        if (card.failedAttempts != 0) {
            card.failedAttempts = 0;
            onChange.run();
        }
        return move(account, to, actorName, amount, note, type, now);
    }

    public static boolean isPin(String pin) {
        return pin.length() == PIN_LENGTH && pin.chars().allMatch(c -> c >= '0' && c <= '9');
    }

    private static String hash(String salt, String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest((salt + ":" + pin).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Drops formatting codes and control characters so stored text cannot restyle another player's screen. */
    public static String clean(String text) {
        StringBuilder result = new StringBuilder(text.length());
        text.codePoints().filter(c -> c != 0xA7 && !Character.isISOControl(c)).forEach(result::appendCodePoint);
        return result.toString().strip();
    }

    static String clip(String text, int length) {
        String cleaned = clean(text);
        return cleaned.length() > length ? cleaned.substring(0, length) : cleaned;
    }

    private static String clip(String note) {
        String cleaned = clean(note);
        return cleaned.length() > MAX_NOTE_LENGTH ? cleaned.substring(0, MAX_NOTE_LENGTH) : cleaned;
    }

    private void record(Account account, Transaction transaction) {
        account.history.addFirst(transaction);
        int limit = Math.max(1, historySize.getAsInt());
        while (account.history.size() > limit) {
            account.history.removeLast();
        }
    }
}
