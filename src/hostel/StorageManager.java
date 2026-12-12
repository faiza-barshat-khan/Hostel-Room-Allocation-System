package hostel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reads and writes one plain-text snapshot. The Hostel never accesses files. */
public class StorageManager {
    private static final String HEADER = "HOSTEL_V1";
    private final Path file;

    public StorageManager(Path file) { this.file = file.toAbsolutePath(); }

    public void save(Hostel hostel) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Resident r : hostel.getResidents()) {
            lines.add(String.join("\t", "RESIDENT", r.getId(), r.getName(), r.getContact()));
        }
        for (Room room : hostel.getRooms()) {
            lines.add(String.join("\t", "ROOM", room.getRoomNo(), room.getType().name()));
        }
        for (RoomAllocation a : hostel.getHistory()) {
            String end = a.getVacatedDate() == null ? "-" : a.getVacatedDate().toString();
            lines.add(String.join("\t", "ALLOCATION", String.valueOf(a.getAllocationId()),
                    a.getResident().getId(), a.getRoom().getRoomNo(), a.getAllocatedDate().toString(),
                    a.getStatus().name(), end));
        }
        for (Map.Entry<String, RoomType> request : hostel.getPendingRequests().entrySet()) {
            lines.add(String.join("\t", "REQUEST", request.getKey(), request.getValue().name()));
        }
        Files.createDirectories(file.getParent());
        // Write a complete temporary file first; replace the old snapshot only after writing succeeds.
        Path temp = Files.createTempFile(file.getParent(), "hostel-", ".tmp");
        try {
            Files.write(temp, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public Hostel load() throws IOException {
        // Build a fresh object. Never return partially loaded data on failure.
        Hostel hostel = new Hostel();
        if (Files.notExists(file)) return hostel;
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) throw new IOException("Invalid hostel file header.");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            String[] p = lines.get(i).split("\t", -1);
            try {
                switch (p[0]) {
                    case "RESIDENT":
                        requireColumns(p, 4);
                        hostel.registerResident(new Resident(p[1], p[2], p[3]));
                        break;
                    case "ROOM":
                        requireColumns(p, 3);
                        hostel.addRoom(Hostel.createRoom(RoomType.valueOf(p[2]), p[1]));
                        break;
                    case "ALLOCATION":
                        requireColumns(p, 7);
                        LocalDate end = p[6].equals("-") ? null : LocalDate.parse(p[6]);
                        hostel.restoreAllocation(new RoomAllocation(Integer.parseInt(p[1]),
                                hostel.findResident(p[2]), hostel.findRoom(p[3]), LocalDate.parse(p[4]),
                                end, AllocationStatus.valueOf(p[5])));
                        break;
                    case "REQUEST":
                        requireColumns(p, 3);
                        if (hostel.getPendingRequests().containsKey(p[1])) throw new HostelException("Duplicate request.");
                        hostel.requestRoom(p[1], RoomType.valueOf(p[2]));
                        break;
                    default: throw new IllegalArgumentException("Unknown record type.");
                }
            } catch (HostelException | IllegalArgumentException | DateTimeParseException e) {
                throw new IOException("Invalid data at line " + (i + 1) + ": " + e.getMessage(), e);
            }
        }
        return hostel;
    }

    private static void requireColumns(String[] parts, int expected) {
        if (parts.length != expected) throw new IllegalArgumentException("Wrong number of fields.");
    }
}
