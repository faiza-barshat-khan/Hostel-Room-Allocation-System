package hostel;

import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Manages local user accounts and the current login session. */
public class AccountRegistry {
    private final Map<String, UserAccount> accounts = new LinkedHashMap<>();
    private UserAccount currentAccount;

    public void initializeAdmin(String password) throws HostelException {
        if (hasAdmin()) throw new HostelException("Administrator account already exists.");
        UserAccount admin = AuthenticationManager.createAccount("admin", UserRole.ADMIN, password);
        accounts.put(admin.getUserId(), admin);
    }

    public void registerStudent(Hostel hostel, String id, String name,
            String contact, String password) throws HostelException {
        Resident resident = new Resident(id, name, contact);
        String studentId = resident.getId();
        if (studentId.equalsIgnoreCase("admin")) throw new HostelException("This user ID is reserved.");
        if (accounts.containsKey(studentId)) throw new HostelException("Student account already exists.");
        UserAccount account = AuthenticationManager.createAccount(studentId, UserRole.STUDENT, password);
        hostel.registerResident(resident);
        accounts.put(studentId, account);
    }

    // Delete both records, only if the hostel's history rules permit deletion.
    public void deleteStudent(Hostel hostel, String id) throws HostelException {
        requireRole(UserRole.ADMIN);
        Resident resident = hostel.findResident(id);
        UserAccount account = accounts.get(resident.getId());
        if (account == null || account.getRole() != UserRole.STUDENT)
            throw new HostelException("Student account not found.");
        hostel.deleteResident(resident.getId());
        accounts.remove(resident.getId());
    }

    public UserAccount login(String userId, String password, UserRole requiredRole) throws HostelException {
        currentAccount = null;
        UserAccount account = userId == null ? null : accounts.get(userId.trim());
        if (account == null || requiredRole == null || account.getRole() != requiredRole
                || !AuthenticationManager.verifyPassword(account, password))
            throw new HostelException("Invalid credentials or portal access.");
        currentAccount = account;
        return account;
    }

    public UserAccount requireRole(UserRole role) throws HostelException {
        if (currentAccount == null || currentAccount.getRole() != role)
            throw new HostelException("Access denied.");
        return currentAccount;
    }

    public UserAccount getCurrentAccount() { return currentAccount; }
    public void logout() { currentAccount = null; }
    public boolean hasAdmin() { return accounts.containsKey("admin"); }
    List<UserAccount> getAccounts() { return new ArrayList<>(accounts.values()); }

    void restoreAccount(Hostel hostel, UserAccount account) throws HostelException {
        String id = account.getUserId();
        if (accounts.containsKey(id)) throw new HostelException("Duplicate saved account.");
        if (account.getRole() == UserRole.ADMIN) {
            if (!id.equals("admin")) throw new HostelException("Invalid administrator account.");
        } else {
            if (id.equalsIgnoreCase("admin")) throw new HostelException("Reserved student ID.");
            hostel.findResident(id);
        }
        byte[] salt = Base64.getDecoder().decode(account.getSalt());
        byte[] hash = Base64.getDecoder().decode(account.getPasswordHash());
        if (salt.length != 16 || hash.length != 32) throw new HostelException("Invalid saved password credentials.");
        accounts.put(id, account);
    }
}
