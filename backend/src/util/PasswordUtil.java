
package util;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PasswordUtil {

    private static final int ITERATIONS = 120000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    public static final int MAX_PASSWORD_LENGTH = 128;

    // Generate a secure password hash
    public static String hashPassword(String password) {

        if (password == null
                || password.isEmpty()
                || password.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                "Password must not exceed 128 characters."
            );
        }

        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);

        char[] passwordChars = password.toCharArray();
        PBEKeySpec spec = null;

        try {
            spec = new PBEKeySpec(
                passwordChars,
                salt,
                ITERATIONS,
                KEY_LENGTH
            );

            SecretKeyFactory factory =
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] hash = factory.generateSecret(spec).getEncoded();

            return ITERATIONS + ":"
                    + Base64.getEncoder().encodeToString(salt) + ":"
                    + Base64.getEncoder().encodeToString(hash);

        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException(
                "Password hashing failed.", e
            );

        } finally {
            if (spec != null) {
                spec.clearPassword();
            }
            Arrays.fill(passwordChars, '\0');
        }
    }

    // Verify a password against its stored hash
    public static boolean verifyPassword(
            String password,
            String storedHash
    ) {

        if (password == null || storedHash == null
                || password.length() > MAX_PASSWORD_LENGTH) {
            return false;
        }

        char[] passwordChars = password.toCharArray();
        PBEKeySpec spec = null;

        try {
            String[] parts = storedHash.split(":",-1);

            if (parts.length != 3) {
                return false;
            }

            int iterations = Integer.parseInt(parts[0]);
            byte[] salt = Base64.getDecoder().decode(parts[1]);
            byte[] expectedHash =
                Base64.getDecoder().decode(parts[2]);

            if (iterations <= 0
                    || salt.length != SALT_LENGTH
                    || expectedHash.length != KEY_LENGTH / 8) {
                return false;
            }

            spec = new PBEKeySpec(
                passwordChars,
                salt,
                iterations,
                KEY_LENGTH
            );

            SecretKeyFactory factory =
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] actualHash =
                factory.generateSecret(spec).getEncoded();

            if (actualHash.length != expectedHash.length) {
                return false;
            }

            int difference = 0;

            for (int i = 0; i < actualHash.length; i++) {
                difference |= actualHash[i] ^ expectedHash[i];
            }

            return difference == 0;

        } catch (NoSuchAlgorithmException
                | InvalidKeySpecException
                | IllegalArgumentException e) {

            return false;

        } finally {
            if (spec != null) {
                spec.clearPassword();
            }
            Arrays.fill(passwordChars, '\0');
        }
    }
}
