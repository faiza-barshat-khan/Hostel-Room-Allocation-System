package hostel;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Business logic only: no JavaFX, no files. */
public class Hostel {
    private final Map<String, Resident> residents = new LinkedHashMap<>();
    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final List<RoomAllocation> history = new ArrayList<>();
    private final Map<String, RoomType> requests = new LinkedHashMap<>();
    private int nextId = 1;

    public void registerResident(Resident resident) throws HostelException {
        if (residents.containsKey(resident.getId())) throw new HostelException("Student ID already exists.");
        residents.put(resident.getId(), resident);
    }

    public void addRoom(Room room) throws HostelException {
        if (rooms.containsKey(room.getRoomNo())) throw new HostelException("Room number already exists.");
        rooms.put(room.getRoomNo(), room);
    }

    public static Room createRoom(RoomType type, String number) {
        if (type == null) throw new IllegalArgumentException("Select a room type.");
        switch (type) {
            case SINGLE: return new SingleRoom(number);
            case DOUBLE: return new DoubleRoom(number);
            case TRIPLE: return new TripleRoom(number);
            default: throw new IllegalArgumentException("Unknown room type.");
        }
    }

    public Resident findResident(String id) throws HostelException {
        Resident resident = residents.get(id.trim());
        if (resident == null) throw new HostelException("Student not found: " + id);
        return resident;
    }

    public Room findRoom(String number) throws HostelException {
        Room room = rooms.get(number.trim());
        if (room == null) throw new HostelException("Room not found: " + number);
        return room;
    }

    // Only records without allocation history can be deleted, so history stays valid.
    public void deleteResident(String id) throws HostelException {
        Resident resident = findResident(id);
        for (RoomAllocation a : history) {
            if (a.getResident() == resident) throw new HostelException("Cannot delete a student with allocation history.");
        }
        requests.remove(resident.getId());
        residents.remove(resident.getId());
    }

    public void deleteRoom(String number) throws HostelException {
        Room room = findRoom(number);
        for (RoomAllocation a : history) {
            if (a.getRoom() == room) throw new HostelException("Cannot delete a room with allocation history.");
        }
        rooms.remove(room.getRoomNo());
    }

    public void requestRoom(String id, RoomType type) throws HostelException {
        Resident resident = findResident(id);
        if (type == null) throw new IllegalArgumentException("Select a room type.");
        if (resident.hasActiveRoom()) throw new HostelException("Student already has an active room.");
        requests.put(resident.getId(), type); // requesting again updates the preference
    }

    public void cancelRequest(String id) throws HostelException {
        Resident resident = findResident(id);
        if (!requests.containsKey(resident.getId())) throw new HostelException("No pending request for this student.");
        requests.remove(resident.getId());
    }

    public RoomAllocation allocateRoom(String id, String number) throws HostelException {
        Resident resident = findResident(id);
        Room room = findRoom(number);
        if (resident.hasActiveRoom()) throw new HostelException("Student already has Room " + resident.getCurrentRoom().getRoomNo() + ".");
        if (room.isFull()) throw new RoomFullException(room.getRoomNo());
        RoomType requested = requests.get(resident.getId());
        if (requested != null && requested != room.getType()) {
            throw new HostelException("Student requested " + requested + ". Choose that room type or update/cancel the request first.");
        }
        RoomAllocation allocation = new RoomAllocation(nextId, resident, room, LocalDate.now(), null, AllocationStatus.ACTIVE);
        room.addOccupant(resident);
        resident.setCurrentRoom(room);
        history.add(allocation);
        nextId++;
        requests.remove(resident.getId());
        return allocation;
    }

    public void vacateRoom(String id) throws HostelException {
        Resident resident = findResident(id);
        if (!resident.hasActiveRoom()) throw new HostelException("Student has no active room to vacate.");
        for (RoomAllocation a : history) {
            if (a.getResident() == resident && a.isActive()) {
                a.vacate();
                a.getRoom().removeOccupant(resident);
                resident.setCurrentRoom(null);
                return;
            }
        }
        throw new HostelException("Active allocation record not found.");
    }

    // Only used when loading a saved file. Rebuilds occupancy from the history.
    void restoreAllocation(RoomAllocation allocation) throws HostelException {
        for (RoomAllocation a : history) {
            if (a.getAllocationId() == allocation.getAllocationId()) throw new HostelException("Duplicate allocation ID.");
        }
        Resident resident = allocation.getResident();
        if (allocation.isActive()) {
            if (resident.hasActiveRoom()) throw new HostelException("Multiple active rooms for " + resident.getId());
            allocation.getRoom().addOccupant(resident);
            resident.setCurrentRoom(allocation.getRoom());
        }
        history.add(allocation);
        nextId = Math.max(nextId, allocation.getAllocationId() + 1);
    }

    public List<Resident> getResidents() { return new ArrayList<>(residents.values()); }
    public List<Room> getRooms() {
        List<Room> result = new ArrayList<>(rooms.values());
        Collections.sort(result); // calls Room.compareTo() through Comparable
        return result;
    }
    public List<Room> getAvailableRooms() {
        List<Room> result = new ArrayList<>();
        for (Room room : getRooms()) if (!room.isFull()) result.add(room);
        return result;
    }
    public List<RoomAllocation> getHistory() { return new ArrayList<>(history); }
    public Map<String, RoomType> getPendingRequests() { return new LinkedHashMap<>(requests); }
}
