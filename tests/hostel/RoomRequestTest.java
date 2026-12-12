
package hostel;

public class RoomRequestTest {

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

        RoomRequest request =
                new RoomRequest(1, "S001", RoomType.SINGLE);

        check("New request is pending",
                request.getStatus() == RequestStatus.PENDING);

        check("Student ID stored correctly",
                request.getStudentId().equals("S001"));

        check("Submission date recorded",
                request.getSubmittedDate() != null);

        check("Pending request has no decision date",
                request.getDecisionDate() == null);

        check("Pending request has no allocation ID",
                request.getAllocationId() == null);

        // Update a pending request
        request.updateRoomType(RoomType.DOUBLE);

        check("Pending request updated successfully",
                request.getRoomType() == RoomType.DOUBLE);

        // Approve a request
        request.approve(101);

        check("Request approved successfully",
                request.getStatus() == RequestStatus.APPROVED);

        check("Allocation ID recorded",
                Integer.valueOf(101).equals(
                        request.getAllocationId()));

        check("Decision date recorded",
                request.getDecisionDate() != null);

        // Attempt to modify an approved request
        boolean denied = false;

        try {
            request.updateRoomType(RoomType.TRIPLE);
        } catch (HostelException e) {
            denied = true;
        }

        check("Approved request cannot be updated", denied);

        // Attempt to process an approved request again
        denied = false;

        try {
            request.reject();
        } catch (HostelException e) {
            denied = true;
        }

        check("Approved request cannot be rejected", denied);

        // Reject a separate request
        RoomRequest rejected =
                new RoomRequest(2, "S002", RoomType.TRIPLE);

        rejected.reject();

        check("Request rejected successfully",
                rejected.getStatus() == RequestStatus.REJECTED);

        // Cancel a separate request
        RoomRequest cancelled =
                new RoomRequest(3, "S003", RoomType.SINGLE);

        cancelled.cancel();

        check("Request cancelled successfully",
                cancelled.getStatus() == RequestStatus.CANCELLED);

        // Attempt to approve a cancelled request
        denied = false;

        try {
            cancelled.approve(102);
        } catch (HostelException e) {
            denied = true;
        }

        check("Cancelled request cannot be approved", denied);

        // Invalid request information
        denied = false;

        try {
            new RoomRequest(0, "S004", RoomType.SINGLE);
        } catch (IllegalArgumentException e) {
            denied = true;
        }

        check("Invalid request ID rejected", denied);

        System.out.println("-------------------------");
        System.out.println("Passed: " + passed + "/" + total);
    }
}
