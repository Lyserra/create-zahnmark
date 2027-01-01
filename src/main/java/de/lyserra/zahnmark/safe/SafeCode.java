package de.lyserra.zahnmark.safe;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.random.RandomGenerator;

/** A safe's number code, stored only as a salted hash. */
public record SafeCode(String salt, String hash) {
    public static final int MIN_LENGTH = 4;
    public static final int MAX_LENGTH = 8;

    public static boolean isValid(String code) {
        return code.length() >= MIN_LENGTH && code.length() <= MAX_LENGTH
                && code.chars().allMatch(c -> c >= '0' && c <= '9');
    }

    public static SafeCode of(String code, RandomGenerator random) {
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        String hex = HexFormat.of().formatHex(salt);
        return new SafeCode(hex, digest(hex, code));
    }

    public boolean matches(String code) {
        return isValid(code) && MessageDigest.isEqual(digest(salt, code).getBytes(StandardCharsets.UTF_8),
                hash.getBytes(StandardCharsets.UTF_8));
    }

    private static String digest(String salt, String code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest((salt + ":" + code).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
