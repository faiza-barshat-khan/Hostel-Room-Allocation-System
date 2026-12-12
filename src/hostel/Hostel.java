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
    private final Map<Integer, RoomRequest> requests = new LinkedHashMap<>();
    private int nextRequestId = 1;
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
        for (RoomRequest request : requests.values()) {
            if (request.getStudentId().equals(resident.getId())) {
                throw new HostelException("Cannot delete a student with request history.");
            }
        }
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
        RoomRequest pending = findPendingRequest(resident.getId());
        if (pending != null) {
            pending.updateRoomType(type);
        } else {
            RoomRequest request = new RoomRequest(nextRequestId, resident.getId(), type);
            requests.put(nextRequestId, request);
            nextRequestId++;
        }
    }

    public void cancelRequest(String id) throws HostelException {
        Resident resident = findResident(id);
        requirePendingRequest(resident.getId()).cancel();
    }

    public void rejectRequest(String id) throws HostelException {
        Resident resident = findResident(id);
        requirePendingRequest(resident.getId()).reject();
    }

    private RoomRequest findPendingRequest(String id) {
        for (RoomRequest request : requests.values()) {
            if (request.isPending() && request.getStudentId().equals(id)) {
                return request;
            }
        }
        return null;
    }

    private RoomRequest requirePendingRequest(String id) throws HostelException {
        RoomRequest request = findPendingRequest(id);
        if (request == null) throw new HostelException("No pending request for this student.");
        return request;
    }

    public RoomAllocation allocateRoom(String id, String number) throws HostelException {
        Resident resident = findResident(id);
        Room room = findRoom(number);
        if (resident.hasActiveRoom()) throw new HostelException("Student already has Room " + resident.getCurrentRoom().getRoomNo() + ".");
        if (room.isFull()) throw new RoomFullException(room.getRoomNo());
        RoomRequest pending = findPendingRequest(resident.getId());
        RoomType requested = pending == null ? null : pending.getRoomType();
        if (requested != null && requested != room.getType()) {
            throw new HostelException("Student requested " + requested + ". Choose that room type or update/cancel the request first.");
        }
        RoomAllocation allocation = new RoomAllocation(nextId, resident, room, LocalDate.now(), null, AllocationStatus.ACTIVE);
        room.addOccupant(resident);
        // If approval fails, undo the occupancy change before committing the allocation.
        try {
            if (pending != null) pending.approve(allocation.getAllocationId());
        } catch (HostelException | RuntimeException e) {
            room.removeOccupant(resident);
            throw e;
        }
        resident.setCurrentRoom(room);
        history.add(allocation);
        nextId++;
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
    // Retain the old pending-request view for compatibility with the original GUI.
    public Map<String, RoomType> getPendingRequests() {
        Map<String, RoomType> pending = new LinkedHashMap<>();
        for (RoomRequest request : requests.values()) {
            if (request.isPending()) pending.put(request.getStudentId(), request.getRoomType());
        }
        return pending;
    }

    public List<RoomRequest> getRequestHistory() {
        return new ArrayList<>(requests.values());
    }

    public List<RoomRequest> getStudentRequests(String id) throws HostelException {
        Resident resident = findResident(id);
        List<RoomRequest> result = new ArrayList<>();
        for (RoomRequest request : requests.values()) {
            if (request.getStudentId().equals(resident.getId())) result.add(request);
        }
        return result;
    }

    // Restore a previously saved room request
    void restoreRequest(RoomRequest request)
            throws HostelException {

        Resident resident =
                findResident(request.getStudentId());

        if (requests.containsKey(request.getRequestId())) {
            throw new HostelException(
                    "Duplicate request ID.");
        }

        if (request.getRequestId() == Integer.MAX_VALUE) {
            throw new HostelException(
                    "Invalid request ID.");
        }

        if (request.isPending()) {

            if (resident.hasActiveRoom()) {
                throw new HostelException(
                        "Allocated student has a pending request.");
            }

            if (findPendingRequest(resident.getId()) != null) {
                throw new HostelException(
                        "Duplicate pending request.");
            }
        }

        if (request.getStatus() == RequestStatus.APPROVED) {

            boolean validAllocation = false;

            for (RoomAllocation allocation : history) {

                if (allocation.getAllocationId()
                        == request.getAllocationId()
                        && allocation.getResident() == resident
                        && allocation.getRoom().getType()
                        == request.getRoomType()) {

                    validAllocation = true;
                    break;
                }
            }

            if (!validAllocation) {
                throw new HostelException(
                        "Invalid request allocation reference.");
            }

            for (RoomRequest existing : requests.values()) {
                if (request.getAllocationId().equals(
                        existing.getAllocationId())) {
                    throw new HostelException(
                            "Duplicate request allocation reference.");
                }
            }
        }

        requests.put(request.getRequestId(), request);

        nextRequestId = Math.max(
                nextRequestId, request.getRequestId() + 1);
    }

}
