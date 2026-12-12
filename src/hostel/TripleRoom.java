package hostel;

public class TripleRoom extends Room {
    public TripleRoom(String roomNo) { super(roomNo, 3); }
    @Override public RoomType getType() { return RoomType.TRIPLE; }
    @Override public double calculateFee() { return 2500.0; }
}
