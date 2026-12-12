package hostel;

import java.time.LocalDate;

/** A permanent record of a student's room assignment. */
public class RoomAllocation {
    private final int id;
    private final Resident resident;
    private final Room room;
    private final LocalDate allocatedDate;
    private LocalDate vacatedDate;
    private AllocationStatus status;

    RoomAllocation(int id, Resident resident, Room room, LocalDate allocatedDate,
                   LocalDate vacatedDate, AllocationStatus status) {
        if (id <= 0 || resident == null || room == null || allocatedDate == null || status == null) {
            throw new IllegalArgumentException("Invalid allocation record.");
        }
        if ((status == AllocationStatus.ACTIVE && vacatedDate != null)
                || (status == AllocationStatus.VACATED && vacatedDate == null)
                || (vacatedDate != null && vacatedDate.isBefore(allocatedDate))) {
            throw new IllegalArgumentException("Invalid allocation dates or status.");
        }
        this.id = id;
        this.resident = resident;
        this.room = room;
        this.allocatedDate = allocatedDate;
        this.vacatedDate = vacatedDate;
        this.status = status;
    }

    public int getAllocationId() { return id; }
    public Resident getResident() { return resident; }
    public Room getRoom() { return room; }
    public LocalDate getAllocatedDate() { return allocatedDate; }
    public LocalDate getVacatedDate() { return vacatedDate; }
    public AllocationStatus getStatus() { return status; }
    public boolean isActive() { return status == AllocationStatus.ACTIVE; }

    void vacate() throws HostelException {
        if (!isActive()) throw new HostelException("This allocation has already ended.");
        LocalDate today = LocalDate.now();
        if (today.isBefore(allocatedDate)) throw new HostelException("System date is before the allocation date.");
        vacatedDate = today;
        status = AllocationStatus.VACATED;
    }
}
