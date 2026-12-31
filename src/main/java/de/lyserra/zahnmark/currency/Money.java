package de.lyserra.zahnmark.currency;

import java.util.EnumMap;
import java.util.Map;
import java.util.StringJoiner;

/** Amounts are counted in Stüber, the smallest coin. */
public final class Money {
    private static final Denomination[] DESCENDING = {
            Denomination.DUKAT, Denomination.TALER, Denomination.GROSCHEN, Denomination.STUEBER};

    private Money() {
    }

    public static long value(Denomination denomination, long count) {
        return Math.multiplyExact(denomination.value(), count);
    }

    public static Map<Denomination, Long> breakdown(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("negative amount");
        }
        Map<Denomination, Long> coins = new EnumMap<>(Denomination.class);
        long rest = amount;
        for (Denomination denomination : DESCENDING) {
            long count = rest / denomination.value();
            if (count > 0) {
                coins.put(denomination, count);
                rest -= count * denomination.value();
            }
        }
        return coins;
    }

    public static String format(long amount) {
        if (amount == 0) {
            return "0 S";
        }
        StringJoiner text = new StringJoiner(" ", amount < 0 ? "-" : "", "");
        breakdown(Math.abs(amount)).forEach((denomination, count) ->
                text.add(count + " " + Character.toUpperCase(denomination.id().charAt(0))));
        return text.toString();
    }
}
