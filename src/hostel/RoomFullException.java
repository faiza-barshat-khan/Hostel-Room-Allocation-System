package hostel;

/** A specific business-rule exception for a full room. */
public class RoomFullException extends HostelException {
    public RoomFullException(String roomNo) {
        super("Room " + roomNo + " is full. No free bed available.");
    }
}
