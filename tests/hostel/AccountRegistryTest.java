
package hostel;

public class AccountRegistryTest {

    private static int passed = 0;
    private static int total = 0;

    private static void check(String test, boolean result) {
        total++;

        if (result) {
            passed++;
            System.out.println("PASS: " + test);
        } else {
            System.out.println("FAIL: " + test);
        }
    }

    public static void main(String[] args)
            throws HostelException {

        Hostel hostel = new Hostel();
        AccountRegistry registry = new AccountRegistry();

        // Administrator setup
        registry.initializeAdmin("Admin1234");

        check("Administrator account created",
                registry.hasAdmin());

        // Student registration
        registry.registerStudent(
                hostel, "S001", "Ayesha Rahman",
                "ayesha@example.com", "Student123");

        check("Student registered in hostel",
                hostel.getResidents().size() == 1);

        // Student login
        registry.login(
                "S001", "Student123", UserRole.STUDENT);

        check("Student login successful",
                registry.getCurrentAccount() != null);

        check("Correct student identity",
                registry.getCurrentAccount()
                        .getUserId().equals("S001"));

        check("Student permission granted",
                registry.requireRole(UserRole.STUDENT)
                        .getRole() == UserRole.STUDENT);

        // Student attempts administrator operation
        boolean denied = false;

        try {
            registry.requireRole(UserRole.ADMIN);
        } catch (HostelException e) {
            denied = true;
        }

        check("Student denied administrator permission",
                denied);

        // Logout
        registry.logout();

        check("Session cleared after logout",
                registry.getCurrentAccount() == null);

        // Student attempts administrator login
        denied = false;

        try {
            registry.login(
                    "S001", "Student123", UserRole.ADMIN);
        } catch (HostelException e) {
            denied = true;
        }

        check("Student cannot enter admin portal", denied);

        // Incorrect password
        denied = false;

        try {
            registry.login(
                    "S001", "WrongPassword", UserRole.STUDENT);
        } catch (HostelException e) {
            denied = true;
        }

        check("Incorrect login rejected", denied);

        // Administrator login
        registry.login(
                "admin", "Admin1234", UserRole.ADMIN);

        check("Administrator login successful",
                registry.requireRole(UserRole.ADMIN)
                        .getRole() == UserRole.ADMIN);

        // Duplicate student registration
        denied = false;

        try {
            registry.registerStudent(
                    hostel, "S001", "Another Student",
                    "", "Student456");
        } catch (HostelException e) {
            denied = true;
        }

        check("Duplicate account rejected", denied);

        check("No duplicate resident created",
                hostel.getResidents().size() == 1);

        registry.logout();

        // Protected access after logout
        denied = false;

        try {
            registry.requireRole(UserRole.ADMIN);
        } catch (HostelException e) {
            denied = true;
        }

        check("Protected access denied after logout",
                denied);

        System.out.println("-------------------------");
        System.out.println("Passed: " + passed + "/" + total);
    }
}
