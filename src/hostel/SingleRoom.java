package hostel;

public class SingleRoom extends Room {
    public SingleRoom(String roomNo) { super(roomNo, 1); }
    @Override public RoomType getType() { return RoomType.SINGLE; }
    @Override public double calculateFee() { return 5000.0; }
}
