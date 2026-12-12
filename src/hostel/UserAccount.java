
package hostel;

public class UserAccount {

    private final String userId;
    private final UserRole role;
    private final String salt;
    private final String passwordHash;

    public UserAccount(String userId, UserRole role,
                       String salt, String passwordHash) {

        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID is required.");
        }

        if (role == null) {
            throw new IllegalArgumentException("User role is required.");
        }

        if (salt == null || salt.isBlank()
                || passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException(
                    "Password credentials are required.");
        }

        this.userId = userId.trim();
        this.role = role;
        this.salt = salt;
        this.passwordHash = passwordHash;
    }

    public String getUserId() {
        return userId;
    }

    public UserRole getRole() {
        return role;
    }

    String getSalt() {
        return salt;
    }

    String getPasswordHash() {
        return passwordHash;
    }
}
