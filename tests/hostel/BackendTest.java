package hostel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Standalone backend checks: run as a Java Application; no JUnit or JavaFX required. */
public class BackendTest {
    private static int passed = 0;
    private interface Checked { void run() throws Exception; }
    private static void check(String name, boolean result) {
        if (!result) throw new AssertionError(name);
        System.out.println("PASS: " + name);
        passed++;
    }
    private static void rejects(String name, Class<? extends Exception> type, Checked action) throws Exception {
        try { action.run(); }
        catch (Exception e) {
            check(name, type.isInstance(e));
            return;
        }
        throw new AssertionError(name + " did not reject the input");
    }

    public static void main(String[] args) throws Exception {
        Path folder = Files.createTempDirectory("hostel-backend-test-");
        Path file = folder.resolve("hostel.txt");
        StorageManager storage = new StorageManager(file);
        try {
            Hostel h = storage.load();
            check("Missing file starts empty", h.getRooms().isEmpty() && h.getResidents().isEmpty());
            h.registerResident(new Resident("S1", "A, Student", "a@example.com"));
            h.registerResident(new Resident("S2", "B Student", ""));
            h.registerResident(new Resident("S3", "C Student", ""));
            h.registerResident(new Resident("S4", "D Student", ""));
            check("Register and find residents", h.getResidents().size() == 4 && h.findResident("S1").getName().equals("A, Student"));
            rejects("Blank ID rejected", IllegalArgumentException.class, () -> new Resident(" ", "A", ""));
            rejects("Blank name rejected", IllegalArgumentException.class, () -> new Resident("S9", " ", ""));
            rejects("Duplicate resident rejected", HostelException.class, () -> h.registerResident(new Resident("S1", "Other", "")));
            rejects("Tab input rejected", IllegalArgumentException.class, () -> new Resident("S\t9", "A", ""));
            h.addRoom(Hostel.createRoom(RoomType.TRIPLE, "301"));
            h.addRoom(Hostel.createRoom(RoomType.DOUBLE, "201"));
            h.addRoom(Hostel.createRoom(RoomType.SINGLE, "101"));
            List<Room> rooms = h.getRooms();
            check("Room sorting and polymorphic fees", rooms.get(0).getRoomNo().equals("101") && rooms.get(0).calculateFee() == 5000 && rooms.get(1).calculateFee() == 3500 && rooms.get(2).calculateFee() == 2500);
            check("Three room capacities", rooms.get(0).getCapacity() == 1 && rooms.get(1).getCapacity() == 2 && rooms.get(2).getCapacity() == 3);
            rejects("Duplicate room rejected", HostelException.class, () -> h.addRoom(new DoubleRoom("101")));
            rejects("Unknown student rejected", HostelException.class, () -> h.allocateRoom("S9", "101"));
            rejects("Unknown room rejected", HostelException.class, () -> h.allocateRoom("S1", "999"));
            h.requestRoom("S1", RoomType.SINGLE);
            rejects("Request mismatch rejected", HostelException.class, () -> h.allocateRoom("S1", "201"));
            h.allocateRoom("S1", "101");
            check("Allocation updates state and clears request", h.findResident("S1").hasActiveRoom() && h.findRoom("101").isFull() && !h.getPendingRequests().containsKey("S1"));
            rejects("Duplicate active allocation rejected", HostelException.class, () -> h.allocateRoom("S1", "201"));
            rejects("Full room rejected", RoomFullException.class, () -> h.allocateRoom("S2", "101"));
            check("Failed actions leave records unchanged", h.getHistory().size() == 1 && !h.findResident("S2").hasActiveRoom());
            check("Availability excludes full room", h.getAvailableRooms().size() == 2);
            rejects("Cannot request while allocated", HostelException.class, () -> h.requestRoom("S1", RoomType.DOUBLE));
            rejects("Cannot vacate unassigned student", HostelException.class, () -> h.vacateRoom("S2"));
            rejects("Cannot delete assigned student", HostelException.class, () -> h.deleteResident("S1"));
            rejects("Cannot delete occupied room", HostelException.class, () -> h.deleteRoom("101"));
            h.vacateRoom("S1");
            check("Vacate releases bed and keeps dated history", h.findRoom("101").getAvailableBeds() == 1 && !h.findResident("S1").hasActiveRoom() && h.getHistory().get(0).getStatus() == AllocationStatus.VACATED && h.getHistory().get(0).getVacatedDate() != null);
            rejects("Cannot delete historical student", HostelException.class, () -> h.deleteResident("S1"));
            rejects("Cannot delete historical room", HostelException.class, () -> h.deleteRoom("101"));
            h.allocateRoom("S2", "201");
            h.requestRoom("S3", RoomType.TRIPLE);
            h.requestRoom("S4", RoomType.DOUBLE);
            h.cancelRequest("S4");
            check("Cancel request works", !h.getPendingRequests().containsKey("S4"));
            h.deleteResident("S4");
            h.deleteRoom("301");
            check("Delete unused records", h.getResidents().size() == 3 && h.getRooms().size() == 2);
            storage.save(h);
            Hostel restored = storage.load();
            check("Resident and room data restored", restored.getResidents().size() == 3 && restored.getRooms().size() == 2 && restored.findResident("S1").getName().equals("A, Student"));
            check("Active occupancy restored", restored.findRoom("201").getOccupiedCount() == 1 && restored.findResident("S2").hasActiveRoom());
            check("Vacated history restored", restored.getHistory().size() == 2 && restored.getHistory().get(0).getStatus() == AllocationStatus.VACATED);
            check("Pending requests restored", restored.getPendingRequests().get("S3") == RoomType.TRIPLE);
            restored.addRoom(new TripleRoom("301"));
            check("Allocation ID continues after loading", restored.allocateRoom("S3", "301").getAllocationId() == 3);
            storage.save(restored);
            String valid = Files.readString(file);
            Files.writeString(file, valid + "ALLOCATION\tbad\n");
            String damaged = Files.readString(file);
            rejects("Corrupted file is rejected", IOException.class, storage::load);
            check("Failed load does not overwrite damaged file", Files.readString(file).equals(damaged));
            Files.writeString(file, valid + "ALLOCATION\t2\tS2\t201\t2026-12-02\tACTIVE\t-\n");
            rejects("Duplicate allocation ID in file rejected", IOException.class, storage::load);
            Files.writeString(file, "HOSTEL_V1\nRESIDENT\tX\tX\t\nROOM\t101\tSINGLE\nALLOCATION\t1\tX\t101\t2026-12-02\tVACATED\t2026-12-01\n");
            rejects("Invalid allocation dates in file rejected", IOException.class, storage::load);
            System.out.println("TOTAL PASSED: " + passed);
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(folder);
        }
    }
}
