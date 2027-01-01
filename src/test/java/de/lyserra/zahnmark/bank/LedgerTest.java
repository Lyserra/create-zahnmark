package de.lyserra.zahnmark.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LedgerTest {
    private final Ledger ledger = new Ledger(() -> 5, () -> { });
    private final Random random = new Random(1);
    private final UUID anna = UUID.randomUUID();
    private final UUID ben = UUID.randomUUID();

    private String open(UUID owner) {
        return ledger.open(owner, "owner", "Konto", 3, random).account().iban();
    }

    private long total() {
        return ledger.all().stream().mapToLong(Account::balance).sum();
    }

    @Test
    void ibanHasValidCheckDigits() {
        String iban = open(anna);
        assertTrue(Iban.isValid(iban));
        char last = iban.charAt(iban.length() - 1);
        assertFalse(Iban.isValid(iban.substring(0, iban.length() - 1) + (last == '9' ? '0' : (char) (last + 1))));
        assertEquals(iban, Iban.normalize(Iban.format(iban).toLowerCase()));
    }

    @Test
    void accountLimitApplies() {
        open(anna);
        open(anna);
        open(anna);
        assertEquals(Result.LIMIT_REACHED, ledger.open(anna, "a", "Viertes", 3, random).result());
        assertEquals(Result.OK, ledger.open(ben, "b", "Erstes", 3, random).result());
    }

    @Test
    void depositAndWithdrawRespectBalanceAndAccess() {
        String iban = open(anna);
        assertEquals(Result.OK, ledger.deposit(iban, anna, "a", 500, 0));
        assertEquals(Result.NO_ACCESS, ledger.withdraw(iban, ben, "b", 1, 0));
        assertEquals(Result.INSUFFICIENT_FUNDS, ledger.withdraw(iban, anna, "a", 501, 0));
        assertEquals(Result.INVALID_AMOUNT, ledger.withdraw(iban, anna, "a", 0, 0));
        assertEquals(Result.INVALID_AMOUNT, ledger.deposit(iban, anna, "a", -5, 0));
        assertEquals(Result.OK, ledger.withdraw(iban, anna, "a", 500, 0));
        assertEquals(0, ledger.find(iban).orElseThrow().balance());
    }

    @Test
    void transferConservesMoney() {
        String from = open(anna);
        String to = open(ben);
        ledger.deposit(from, anna, "a", 1000, 0);
        assertEquals(Result.OK, ledger.transfer(from, Iban.format(to), anna, "a", 400, "Miete", Transaction.Type.TRANSFER, 0));
        assertEquals(Result.INSUFFICIENT_FUNDS, ledger.transfer(from, to, anna, "a", 601, "", Transaction.Type.TRANSFER, 0));
        assertEquals(Result.SAME_ACCOUNT, ledger.transfer(from, from, anna, "a", 1, "", Transaction.Type.TRANSFER, 0));
        assertEquals(Result.NO_ACCESS, ledger.transfer(from, to, ben, "b", 1, "", Transaction.Type.TRANSFER, 0));
        assertEquals(Result.INVALID_AMOUNT, ledger.transfer(from, to, anna, "a", -400, "", Transaction.Type.TRANSFER, 0));
        assertEquals(Result.NO_ACCOUNT, ledger.transfer(from, "ZM00 0000 0000", anna, "a", 1, "", Transaction.Type.TRANSFER, 0));
        assertEquals(600, ledger.find(from).orElseThrow().balance());
        assertEquals(400, ledger.find(to).orElseThrow().balance());
        assertEquals(1000, total());
    }

    @Test
    void overflowIsRejected() {
        String from = open(anna);
        String to = open(ben);
        ledger.deposit(to, ben, "b", Long.MAX_VALUE, 0);
        ledger.deposit(from, anna, "a", 10, 0);
        assertEquals(Result.INVALID_AMOUNT, ledger.transfer(from, to, anna, "a", 1, "", Transaction.Type.TRANSFER, 0));
        assertEquals(Result.INVALID_AMOUNT, ledger.deposit(to, ben, "b", 1, 0));
        assertEquals(10, ledger.find(from).orElseThrow().balance());
    }

    @Test
    void membersMayPayButNotManage() {
        String iban = open(anna);
        String other = open(ben);
        ledger.deposit(iban, anna, "a", 100, 0);
        assertEquals(Result.NOT_OWNER, ledger.addMember(iban, ben, ben, "b"));
        assertEquals(Result.OK, ledger.addMember(iban, anna, ben, "b"));
        assertEquals(Result.ALREADY_MEMBER, ledger.addMember(iban, anna, ben, "b"));
        assertEquals(Result.OK, ledger.withdraw(iban, ben, "b", 40, 0));
        assertEquals(Result.OK, ledger.transfer(iban, other, ben, "b", 10, "", Transaction.Type.TRANSFER, 0));
        assertEquals(Result.NOT_OWNER, ledger.issueCard(iban, ben, "1234", random).result());
        assertEquals(Result.NOT_OWNER, ledger.close(iban, ben));
        assertEquals(Result.OK, ledger.removeMember(iban, anna, ben));
        assertEquals(Result.NO_ACCESS, ledger.withdraw(iban, ben, "b", 1, 0));
    }

    @Test
    void cardLocksAfterThreeWrongPins() {
        String iban = open(anna);
        String shop = open(ben);
        ledger.deposit(iban, anna, "a", 100, 0);
        assertEquals(Result.INVALID_PIN, ledger.issueCard(iban, anna, "12a4", random).result());
        UUID card = ledger.issueCard(iban, anna, "1234", random).card();

        assertEquals(Result.OK, ledger.payByCard(iban, card, "1234", shop, "b", 30, "", Transaction.Type.CARD, 0));
        assertEquals(Result.WRONG_PIN, ledger.payByCard(iban, card, "0000", shop, "b", 30, "", Transaction.Type.CARD, 0));
        assertEquals(Result.WRONG_PIN, ledger.payByCard(iban, card, "0001", shop, "b", 30, "", Transaction.Type.CARD, 0));
        assertEquals(Result.CARD_LOCKED, ledger.payByCard(iban, card, "0002", shop, "b", 30, "", Transaction.Type.CARD, 0));
        assertEquals(Result.CARD_LOCKED, ledger.payByCard(iban, card, "1234", shop, "b", 30, "", Transaction.Type.CARD, 0));
        assertEquals(Result.NOT_OWNER, ledger.setCardLocked(iban, ben, card, false));
        assertEquals(Result.OK, ledger.setCardLocked(iban, anna, card, false));
        assertEquals(Result.OK, ledger.payByCard(iban, card, "1234", shop, "b", 30, "", Transaction.Type.CARD, 0));
        assertEquals(Result.NO_CARD, ledger.payByCard(iban, UUID.randomUUID(), "1234", shop, "b", 1, "", Transaction.Type.CARD, 0));
        assertEquals(40, ledger.find(iban).orElseThrow().balance());
        assertEquals(100, total());
    }

    @Test
    void correctPinResetsTheCounter() {
        String iban = open(anna);
        String shop = open(ben);
        ledger.deposit(iban, anna, "a", 100, 0);
        UUID card = ledger.issueCard(iban, anna, "4711", random).card();
        for (int round = 0; round < 3; round++) {
            assertEquals(Result.WRONG_PIN, ledger.payByCard(iban, card, "0000", shop, "b", 1, "", Transaction.Type.CARD, 0));
            assertEquals(Result.WRONG_PIN, ledger.payByCard(iban, card, "0000", shop, "b", 1, "", Transaction.Type.CARD, 0));
            assertEquals(Result.OK, ledger.payByCard(iban, card, "4711", shop, "b", 1, "", Transaction.Type.CARD, 0));
        }
    }

    @Test
    void historyIsCappedAndAccountClosesOnlyWhenEmpty() {
        String iban = open(anna);
        for (int i = 0; i < 9; i++) {
            ledger.deposit(iban, anna, "a", 1, i);
        }
        assertEquals(5, ledger.find(iban).orElseThrow().history().size());
        assertEquals(8, ledger.find(iban).orElseThrow().history().iterator().next().time());
        assertEquals(Result.NOT_EMPTY, ledger.close(iban, anna));
        ledger.withdraw(iban, anna, "a", 9, 0);
        assertEquals(Result.OK, ledger.close(iban, anna));
        assertTrue(ledger.find(iban).isEmpty());
    }

    @Test
    void membersMayLeaveAndTextIsCleaned() {
        String iban = open(anna);
        ledger.addMember(iban, anna, ben, "b");
        assertEquals(Result.NOT_OWNER, ledger.removeMember(iban, ben, anna));
        assertEquals(Result.OK, ledger.removeMember(iban, ben, ben));
        assertFalse(ledger.find(iban).orElseThrow().canUse(ben));
        assertEquals("cRot", ledger.open(ben, "b", " \u00a7cRot\n", 3, random).account().name());
    }

    @Test
    void ibansStayUniqueWithAWeakGenerator() {
        java.util.random.RandomGenerator stuck = () -> 0L;
        assertEquals(Result.OK, ledger.open(anna, "a", "Eins", 3, stuck).result());
        assertEquals(Result.LIMIT_REACHED, ledger.open(anna, "a", "Zwei", 3, stuck).result());
    }

    @Test
    void companyRightsDecideWhatEmployeesMayDo() {
        String company = ledger.open(anna, "Anna", "Schmiede", Account.Kind.COMPANY, 2, random).account().iban();
        assertEquals(Result.OK, ledger.credit(company, "x", 1_000, "", Transaction.Type.DEPOSIT, 0));
        assertEquals(Result.OK, ledger.addMember(company, anna, ben, "Ben"));
        Account account = ledger.find(company).orElseThrow();
        assertTrue(account.canCollect(ben));
        assertEquals(Result.NO_ACCESS, ledger.withdraw(company, ben, "Ben", 10, 0));
        assertEquals(Result.NOT_OWNER, ledger.setRights(company, ben, ben, Account.ALL_RIGHTS));
        assertEquals(Result.OK, ledger.setRights(company, anna, ben, Account.COLLECT | Account.WITHDRAW));
        assertEquals(Result.OK, ledger.withdraw(company, ben, "Ben", 10, 0));
        assertFalse(account.canManage(ben));
        assertEquals(Result.NOT_OWNER, ledger.setWage(company, ben, ben, 500));
        assertEquals(Result.OK, ledger.setRights(company, anna, ben, Account.ALL_RIGHTS));
        assertEquals(Result.NOT_OWNER, ledger.setWage(company, ben, ben, 500));
        assertEquals(Result.NOT_OWNER, ledger.setRights(company, ben, ben, Account.ALL_RIGHTS));
        for (int i = 0; i < 3; i++) {
            open(anna);
        }
        assertEquals(3, ledger.accountsOf(anna).stream().filter(a -> a.kind() == Account.Kind.PRIVATE).count());
    }

    @Test
    void wagesArePaidDailyAndCaughtUpLater() {
        String company = ledger.open(anna, "Anna", "Schmiede", Account.Kind.COMPANY, 2, random).account().iban();
        String bens = open(ben);
        ledger.addMember(company, anna, ben, "Ben");
        assertEquals(Result.OK, ledger.setWage(company, anna, ben, 100));
        ledger.credit(company, "x", 150, "", Transaction.Type.DEPOSIT, 0);
        ledger.runPayroll(5, 0);
        assertEquals(0, ledger.find(bens).orElseThrow().balance(), "the first look only notes the day");
        ledger.runPayroll(5, 0);
        ledger.runPayroll(6, 0);
        assertEquals(100, ledger.find(bens).orElseThrow().balance());
        ledger.runPayroll(6, 0);
        assertEquals(100, ledger.find(bens).orElseThrow().balance(), "one wage per day");
        ledger.runPayroll(7, 0);
        assertEquals(150, ledger.find(bens).orElseThrow().balance(), "pays what is there");
        assertEquals(50, ledger.find(company).orElseThrow().owed(ben));
        ledger.credit(company, "x", 500, "", Transaction.Type.DEPOSIT, 0);
        ledger.runPayroll(7, 0);
        assertEquals(200, ledger.find(bens).orElseThrow().balance(), "and makes up the rest later");
        assertEquals(0, ledger.find(company).orElseThrow().owed(ben));
        assertEquals(450, ledger.find(company).orElseThrow().balance());
    }
}
