package hostel;

/** A registered student. The ID cannot change after registration. */
public class Resident {
    private final String id;
    private String name;
    private final String contact;
    private Room currentRoom;

    public Resident(String id, String name, String contact) {
        this.id = clean(id, "Student ID", true);
        setName(name);
        this.contact = clean(contact, "Contact", false);
    }

    // Keep text safe for our simple tab-separated storage format.
    static String clean(String text, String field, boolean required) {
        if (text == null) text = "";
        if (text.contains("\t") || text.contains("\n") || text.contains("\r")) {
            throw new IllegalArgumentException(field + " must be on one line without tabs.");
        }
        text = text.trim();
        if (required && text.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be empty.");
        }
        return text;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getContact() { return contact; }
    public Room getCurrentRoom() { return currentRoom; }
    public boolean hasActiveRoom() { return currentRoom != null; }

    public void setName(String name) {
        this.name = clean(name, "Student name", true);
    }

    // Package-private: the Hostel coordinates changes to allocation state.
    void setCurrentRoom(Room room) { currentRoom = room; }
}
