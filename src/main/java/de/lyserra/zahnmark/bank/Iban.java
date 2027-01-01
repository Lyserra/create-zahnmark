package de.lyserra.zahnmark.bank;

import java.math.BigInteger;
import java.util.Locale;
import java.util.random.RandomGenerator;

/** Fictional account numbers shaped like an IBAN: country code ZM, two check digits, eight digits. */
public final class Iban {
    public static final String COUNTRY = "ZM";
    public static final int LENGTH = 12;
    private static final BigInteger MODULUS = BigInteger.valueOf(97);

    private Iban() {
    }

    public static String random(RandomGenerator random) {
        return of(random.nextInt(100_000_000));
    }

    public static String of(int number) {
        String digits = String.format(Locale.ROOT, "%08d", number);
        int check = 98 - remainder(digits + "00");
        return COUNTRY + String.format(Locale.ROOT, "%02d", check) + digits;
    }

    public static String normalize(String input) {
        return input.replace(" ", "").toUpperCase(Locale.ROOT);
    }

    public static boolean isValid(String iban) {
        if (iban.length() != LENGTH || !iban.startsWith(COUNTRY)) {
            return false;
        }
        for (int i = 2; i < LENGTH; i++) {
            if (iban.charAt(i) < '0' || iban.charAt(i) > '9') {
                return false;
            }
        }
        return remainder(iban.substring(4) + iban.substring(2, 4)) == 1;
    }

    public static String format(String iban) {
        return iban.length() == LENGTH
                ? iban.substring(0, 4) + " " + iban.substring(4, 8) + " " + iban.substring(8)
                : iban;
    }

    /** ISO 7064 mod 97 over the digits with the country code moved behind them (Z = 35, M = 22). */
    private static int remainder(String digitsAndCheck) {
        String number = digitsAndCheck.substring(0, 8) + "3522" + digitsAndCheck.substring(8);
        return new BigInteger(number).mod(MODULUS).intValue();
    }
}
