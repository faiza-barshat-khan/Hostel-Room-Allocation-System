package hostel;

import java.util.ArrayList;
import java.util.List;

/** Abstract parent of the three room types. Comparable is a Java interface. */
public abstract class Room implements Comparable<Room> {
    private final String roomNo;
    private final int capacity;
    private final List<Resident> occupants = new ArrayList<>();

    protected Room(String roomNo, int capacity) {
        this.roomNo = Resident.clean(roomNo, "Room number", true);
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be positive.");
        this.capacity = capacity;
    }

    public abstract RoomType getType();
    public abstract double calculateFee(); // monthly fee per resident

    public String getRoomNo() { return roomNo; }
    public int getCapacity() { return capacity; }
    public int getOccupiedCount() { return occupants.size(); }
    public int getAvailableBeds() { return capacity - occupants.size(); }
    public boolean isFull() { return getAvailableBeds() == 0; }
    public List<Resident> getOccupants() { return new ArrayList<>(occupants); }

    void addOccupant(Resident resident) throws HostelException {
        if (resident == null) throw new IllegalArgumentException("Resident is required.");
        if (occupants.contains(resident)) throw new HostelException("Student is already in this room.");
        if (isFull()) throw new RoomFullException(roomNo);
        occupants.add(resident);
    }

    void removeOccupant(Resident resident) { occupants.remove(resident); }

    // The Comparable contract lets Collections.sort order rooms by room number.
    @Override
    public int compareTo(Room other) { return roomNo.compareTo(other.roomNo); }
}
