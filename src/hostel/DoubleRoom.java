package hostel;

public class DoubleRoom extends Room {
    public DoubleRoom(String roomNo) { super(roomNo, 2); }
    @Override public RoomType getType() { return RoomType.DOUBLE; }
    @Override public double calculateFee() { return 3500.0; }
}
