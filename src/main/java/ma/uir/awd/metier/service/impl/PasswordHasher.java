package ma.uir.awd.metier.service.impl;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordHasher {

    private static final int ITERATIONS = 310000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final int MAX_PASSWORD_LENGTH = 1024;

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    public static String hash(String password) {
        validate(password);

        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);

        byte[] derived = derive(password, salt, ITERATIONS);

        return "pbkdf2_sha256$"
                + ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(derived);
    }

    public static boolean verify(
            String password,
            String storedHash
    ) {
        if (password == null
                || password.isEmpty()
                || password.length() > MAX_PASSWORD_LENGTH
                || storedHash == null) {
            return false;
        }

        try {
            String[] parts = storedHash.split("\\$", -1);

            if (parts.length != 4
                    || !"pbkdf2_sha256".equals(parts[0])) {
                return false;
            }

            int iterations = Integer.parseInt(parts[1]);

            if (iterations != ITERATIONS) {
                return false;
            }

            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);

            if (salt.length != SALT_BYTES
                    || expected.length != KEY_BITS / 8) {
                return false;
            }

            byte[] actual = derive(password, salt, iterations);

            return MessageDigest.isEqual(actual, expected);

        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static byte[] derive(
            String password,
            byte[] salt,
            int iterations
    ) {
        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                salt,
                iterations,
                KEY_BITS
        );

        try {
            return SecretKeyFactory.getInstance(
                    "PBKDF2WithHmacSHA256"
            ).generateSecret(spec).getEncoded();

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Password hashing failed",
                    exception
            );
        } finally {
            spec.clearPassword();
        }
    }

    private static void validate(String password) {
        if (password == null
                || password.length() < 12
                || password.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must contain 12 to 1024 characters"
            );
        }
    }
}
