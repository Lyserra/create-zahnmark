package de.lyserra.zahnmark.currency;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.StringJoiner;

/** Amounts are counted in Stüber, the smallest coin. */
public final class Money {
    private static final Pattern TOKEN = Pattern.compile("(\\d{1,18})\\s*([dtgsDTGS]?)\\s*");
    private static final Denomination[] DESCENDING = {
            Denomination.DUKAT, Denomination.TALER, Denomination.GROSCHEN, Denomination.STUEBER};

    /** Upper bound for a single payout in coins, so one request cannot flood an inventory. */
    public static final long MAX_PAYOUT = 6_400_000;

    private Money() {
    }

    public static long value(Denomination denomination, long count) {
        return Math.multiplyExact(denomination.value(), count);
    }

    public static Map<Denomination, Long> breakdown(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("negative amount");
        }
        Map<Denomination, Long> coins = new LinkedHashMap<>();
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

    /** Reads "250" (Stüber) or amounts by coin such as "2d 3t 5g 4s". Empty if the text is no valid amount. */
    public static OptionalLong parse(String text) {
        Matcher matcher = TOKEN.matcher(text.strip());
        long sum = 0;
        int end = 0;
        try {
            while (matcher.lookingAt()) {
                long count = Long.parseLong(matcher.group(1));
                String unit = matcher.group(2).toLowerCase(Locale.ROOT);
                Denomination denomination = Denomination.STUEBER;
                for (Denomination candidate : Denomination.values()) {
                    if (!unit.isEmpty() && candidate.id().charAt(0) == unit.charAt(0)) {
                        denomination = candidate;
                    }
                }
                sum = Math.addExact(sum, value(denomination, count));
                end = matcher.end();
                matcher.region(end, matcher.regionEnd());
            }
        } catch (ArithmeticException | NumberFormatException e) {
            return OptionalLong.empty();
        }
        return end == 0 || end != matcher.regionEnd() ? OptionalLong.empty() : OptionalLong.of(sum);
    }
}
