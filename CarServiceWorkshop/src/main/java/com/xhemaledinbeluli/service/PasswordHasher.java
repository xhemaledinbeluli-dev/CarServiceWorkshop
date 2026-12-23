package com.xhemaledinbeluli.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Turns a password into a hash that cannot be turned back (NFR-03).
 * PBKDF2 is slow on purpose, so guessing many passwords takes very long.
 * The random salt gives two people with the same password different hashes.
 */
final class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;

    private PasswordHasher() {
    }

    /** Returns "pbkdf2$iterations$salt$hash", everything that is needed to check the password later. */
    static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        Base64.Encoder base64 = Base64.getEncoder();
        return PREFIX + "$" + ITERATIONS + "$" + base64.encodeToString(salt)
                + "$" + base64.encodeToString(calculate(password, salt, ITERATIONS));
    }

    /** Hashes the typed password with the saved salt and compares the two hashes. */
    static boolean matches(String password, String saved) {
        String[] parts = saved.split("\\$");
        if (parts.length != 4 || !parts[0].equals(PREFIX)) {
            return false; // the random values from 02_seed.sql: no password was set yet
        }
        byte[] salt = Base64.getDecoder().decode(parts[2]);
        byte[] expected = Base64.getDecoder().decode(parts[3]);
        byte[] actual = calculate(password, salt, Integer.parseInt(parts[1]));
        return MessageDigest.isEqual(expected, actual);
    }

    private static byte[] calculate(String password, byte[] salt, int iterations) {
        try {
            PBEKeySpec settings = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(settings).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("This Java version cannot check passwords.", e);
        }
    }
}
