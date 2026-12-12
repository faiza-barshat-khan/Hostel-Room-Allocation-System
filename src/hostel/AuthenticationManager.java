
package hostel;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class AuthenticationManager {

    private static final int ITERATIONS = 600000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    private static final SecureRandom RANDOM =
            new SecureRandom();

    // Create a new account with protected password credentials
    public static UserAccount createAccount(
            String userId, UserRole role, String password) {

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");
        }

        byte[] salt = new byte[SALT_LENGTH];
        RANDOM.nextBytes(salt);

        byte[] hash = hashPassword(password, salt);

        return new UserAccount(
                userId,
                role,
                Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(hash));
    }

    // Verify the password entered during login
    public static boolean verifyPassword(
            UserAccount account, String password) {

        if (account == null || password == null) {
            return false;
        }

        try {
            byte[] salt = Base64.getDecoder()
                    .decode(account.getSalt());

            byte[] storedHash = Base64.getDecoder()
                    .decode(account.getPasswordHash());

            if (salt.length != SALT_LENGTH
                    || storedHash.length != KEY_LENGTH / 8) {
                return false;
            }

            byte[] enteredHash = hashPassword(password, salt);

            return MessageDigest.isEqual(
                    storedHash, enteredHash);

        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    // Generate a password hash using PBKDF2
    private static byte[] hashPassword(
            String password, byte[] salt) {

        char[] characters = password.toCharArray();

        PBEKeySpec spec = new PBEKeySpec(
                characters, salt, ITERATIONS, KEY_LENGTH);

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256");

            return factory.generateSecret(spec).getEncoded();

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "Password processing failed.", e);

        } finally {
            spec.clearPassword();
            Arrays.fill(characters, '\0');
        }
    }
}