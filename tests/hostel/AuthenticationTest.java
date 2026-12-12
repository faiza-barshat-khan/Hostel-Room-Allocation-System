
package hostel;

public class AuthenticationTest {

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

    public static void main(String[] args) {

        UserAccount student =
                AuthenticationManager.createAccount(
                        "S001", UserRole.STUDENT, "Student123");

        UserAccount admin =
                AuthenticationManager.createAccount(
                        "admin", UserRole.ADMIN, "Admin1234");

        check("Correct student password",
                AuthenticationManager.verifyPassword(
                        student, "Student123"));

        check("Incorrect student password rejected",
                !AuthenticationManager.verifyPassword(
                        student, "WrongPassword"));

        check("Correct admin password",
                AuthenticationManager.verifyPassword(
                        admin, "Admin1234"));

        check("Incorrect admin password rejected",
                !AuthenticationManager.verifyPassword(
                        admin, "WrongPassword"));

        check("Student role assigned correctly",
                student.getRole() == UserRole.STUDENT);

        check("Admin role assigned correctly",
                admin.getRole() == UserRole.ADMIN);

        check("Password not stored as plain text",
                !student.getPasswordHash().equals("Student123"));

        UserAccount secondStudent =
                AuthenticationManager.createAccount(
                        "S002", UserRole.STUDENT, "Student123");

        check("Unique salts for identical passwords",
                !student.getSalt().equals(secondStudent.getSalt()));

        check("Different hashes for identical passwords",
                !student.getPasswordHash().equals(
                        secondStudent.getPasswordHash()));

        boolean rejected = false;

        try {
            AuthenticationManager.createAccount(
                    "S003", UserRole.STUDENT, "123");
        } catch (IllegalArgumentException e) {
            rejected = true;
        }

        check("Short password rejected", rejected);

        System.out.println("-------------------------");
        System.out.println("Passed: " + passed + "/" + total);
    }
}
