
package hostel;

public class RequestIntegrationTest {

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

        hostel.registerResident(
                new Resident("S001", "Ayesha", ""));

        hostel.registerResident(
                new Resident("S002", "Nusrat", ""));

        hostel.addRoom(new SingleRoom("101"));
        hostel.addRoom(new DoubleRoom("201"));
        hostel.addRoom(new TripleRoom("301"));

        // Submit a request
        hostel.requestRoom("S001", RoomType.SINGLE);

        RoomRequest request =
                hostel.getStudentRequests("S001").get(0);

        check("Student request created",
                request.getStatus() == RequestStatus.PENDING);

        // Update an existing request
        hostel.requestRoom("S001", RoomType.DOUBLE);

        check("Room preference updated",
                request.getRoomType() == RoomType.DOUBLE);

        check("No duplicate pending request created",
                hostel.getStudentRequests("S001").size() == 1);

        // Attempt to allocate the wrong room type
        boolean denied = false;

        try {
            hostel.allocateRoom("S001", "101");
        } catch (HostelException e) {
            denied = true;
        }

        check("Incorrect room type rejected", denied);

        check("Failed allocation leaves request pending",
                request.isPending());

        // Allocate the correct room
        RoomAllocation allocation =
                hostel.allocateRoom("S001", "201");

        check("Successful allocation approves request",
                request.getStatus() == RequestStatus.APPROVED);

        check("Request linked to correct allocation",
                Integer.valueOf(allocation.getAllocationId())
                        .equals(request.getAllocationId()));

        check("Student assigned to correct room",
                hostel.findResident("S001").getCurrentRoom()
                        .getRoomNo().equals("201"));

        check("Room occupancy updated",
                hostel.findRoom("201").getOccupiedCount() == 1);

        check("Approved request removed from pending list",
                !hostel.getPendingRequests().containsKey("S001"));

        // Student cannot request another room while allocated
        denied = false;

        try {
            hostel.requestRoom("S001", RoomType.TRIPLE);
        } catch (HostelException e) {
            denied = true;
        }

        check("Allocated student cannot request another room",
                denied);

        // Administrator rejects another student's request
        hostel.requestRoom("S002", RoomType.SINGLE);
        hostel.rejectRequest("S002");

        check("Administrator can reject request",
                hostel.getStudentRequests("S002").get(0)
                        .getStatus() == RequestStatus.REJECTED);

        check("Rejected student has no allocation",
                !hostel.findResident("S002").hasActiveRoom());

        // Student submits and cancels another request
        hostel.requestRoom("S002", RoomType.TRIPLE);
        hostel.cancelRequest("S002");

        check("Student request cancellation recorded",
                hostel.getStudentRequests("S002").get(1)
                        .getStatus() == RequestStatus.CANCELLED);

        // Vacate room
        hostel.vacateRoom("S001");

        check("Room vacancy restored",
                hostel.findRoom("201").getAvailableBeds() == 2);

        check("Approved request retained after vacation",
                request.getStatus() == RequestStatus.APPROVED);

        // Submit a new request after vacation
        hostel.requestRoom("S001", RoomType.SINGLE);

        check("Student can request again after vacation",
                hostel.getPendingRequests()
                        .get("S001") == RoomType.SINGLE);

        // Fill the single room with S002
        hostel.allocateRoom("S002", "101");

        denied = false;

        try {
            hostel.allocateRoom("S001", "101");
        } catch (RoomFullException e) {
            denied = true;
        }

        check("Full room allocation rejected", denied);

        check("Full room failure preserves pending request",
                hostel.getPendingRequests()
                        .containsKey("S001"));

        check("Complete request history retained",
                hostel.getRequestHistory().size() == 4);

        System.out.println("-------------------------");
        System.out.println("Passed: " + passed + "/" + total);
    }
}
