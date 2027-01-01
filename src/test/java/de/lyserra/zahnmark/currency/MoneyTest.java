package de.lyserra.zahnmark.currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

class MoneyTest {
    @Test
    void breakdownUsesLargestCoinsFirst() {
        assertEquals(Map.of(Denomination.DUKAT, 2L, Denomination.TALER, 3L, Denomination.STUEBER, 7L),
                Money.breakdown(2307));
    }

    @Test
    void breakdownPreservesValue() {
        for (long amount : new long[]{0, 1, 9, 10, 999, 1000, 123_456_789L}) {
            long sum = Money.breakdown(amount).entrySet().stream()
                    .mapToLong(e -> Money.value(e.getKey(), e.getValue())).sum();
            assertEquals(amount, sum);
        }
    }

    @Test
    void negativeAmountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Money.breakdown(-1));
    }

    @Test
    void valueOverflowIsRejected() {
        assertThrows(ArithmeticException.class, () -> Money.value(Denomination.DUKAT, Long.MAX_VALUE));
    }

    @Test
    void formatListsCoinsFromLargeToSmall() {
        assertEquals("2 D 3 T 7 S", Money.format(2307));
        assertEquals("0 S", Money.format(0));
        assertEquals("-1 G", Money.format(-10));
    }

    @Test
    void parseAcceptsPlainAndCoinAmounts() {
        assertEquals(250, Money.parse("250").orElseThrow());
        assertEquals(2354, Money.parse(" 2d 3T5g 4 s ").orElseThrow());
        assertEquals(2307, Money.parse(Money.format(2307)).orElseThrow());
        assertEquals(true, Money.parse("").isEmpty());
        assertEquals(true, Money.parse("-5").isEmpty());
        assertEquals(true, Money.parse("5x").isEmpty());
        assertEquals(true, Money.parse("999999999999999999d").isEmpty());
    }
}
