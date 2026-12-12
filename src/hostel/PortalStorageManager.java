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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Version 2 persistence for the dual-portal application. */
public class PortalStorageManager {
    private static final String HEADER = "HOSTEL_V2";
    private final Path file;

    public PortalStorageManager(Path file) {
        this.file = file.toAbsolutePath();
    }

    // Return both components of a fully loaded application state.
    public record Snapshot(Hostel hostel, AccountRegistry accounts) { }

    public void save(Hostel hostel, AccountRegistry accounts)
            throws IOException {
        validateAccounts(hostel, accounts);
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);

        for (Resident r : hostel.getResidents()) {
            lines.add(String.join("\t", "RESIDENT", r.getId(),
                    r.getName(), r.getContact()));
        }
        for (Room r : hostel.getRooms()) {
            lines.add(String.join("\t", "ROOM", r.getRoomNo(),
                    r.getType().name()));
        }
        for (RoomAllocation a : hostel.getHistory()) {
            lines.add(String.join("\t", "ALLOCATION",
                    String.valueOf(a.getAllocationId()),
                    a.getResident().getId(), a.getRoom().getRoomNo(),
                    a.getAllocatedDate().toString(), a.getStatus().name(),
                    optional(a.getVacatedDate())));
        }
        for (RoomRequest r : hostel.getRequestHistory()) {
            lines.add(String.join("\t", "REQUEST",
                    String.valueOf(r.getRequestId()), r.getStudentId(),
                    r.getRoomType().name(), r.getSubmittedDate().toString(),
                    r.getStatus().name(), optional(r.getDecisionDate()),
                    optional(r.getAllocationId())));
        }
        for (UserAccount a : accounts.getAccounts()) {
            lines.add(String.join("\t", "ACCOUNT", a.getUserId(),
                    a.getRole().name(), a.getSalt(), a.getPasswordHash()));
        }

        // Write a complete snapshot before replacing the previous file.
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "hostel-v2-", ".tmp");
        try {
            Files.write(temp, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public Snapshot load() throws IOException {
        Hostel hostel = new Hostel();
        AccountRegistry accounts = new AccountRegistry();
        // A first launch starts with an empty state and no active session.
        if (Files.notExists(file)) return new Snapshot(hostel, accounts);

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) {
            throw new IOException("Invalid version-2 hostel file header.");
        }

        // Records are written in dependency order: residents and rooms,
        // allocations, requests, then accounts.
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
                        hostel.restoreAllocation(new RoomAllocation(
                                positiveId(p[1]), hostel.findResident(p[2]),
                                hostel.findRoom(p[3]), LocalDate.parse(p[4]),
                                parseDate(p[6]), AllocationStatus.valueOf(p[5])));
                        break;
                    case "REQUEST":
                        requireColumns(p, 8);
                        hostel.restoreRequest(new RoomRequest(positiveId(p[1]),
                                p[2], RoomType.valueOf(p[3]), LocalDate.parse(p[4]),
                                RequestStatus.valueOf(p[5]), parseDate(p[6]),
                                p[7].equals("-") ? null : positiveId(p[7])));
                        break;
                    case "ACCOUNT":
                        requireColumns(p, 5);
                        accounts.restoreAccount(hostel, new UserAccount(
                                p[1], UserRole.valueOf(p[2]), p[3], p[4]));
                        break;
                    default:
                        throw new IllegalArgumentException("Unknown record type.");
                }
            } catch (HostelException | IllegalArgumentException | DateTimeParseException e) {
                throw new IOException("Invalid data at line " + (i + 1)
                        + ": " + e.getMessage(), e);
            }
        }
        validateAccounts(hostel, accounts);
        return new Snapshot(hostel, accounts);
    }

    // Each resident must have a matching student account, and vice versa.
    // The administrator must be initialized before the first save.
    private static void validateAccounts(Hostel hostel, AccountRegistry accounts)
            throws IOException {
        Set<String> studentIds = new HashSet<>();
        int admins = 0;
        for (UserAccount account : accounts.getAccounts()) {
            if (account.getRole() == UserRole.ADMIN) {
                if (!account.getUserId().equals("admin")) {
                    throw new IOException("Invalid administrator identity.");
                }
                admins++;
            } else {
                if (account.getUserId().equalsIgnoreCase("admin")) {
                    throw new IOException("Reserved student ID.");
                }
                studentIds.add(account.getUserId());
            }
        }
        Set<String> residentIds = new HashSet<>();
        for (Resident resident : hostel.getResidents()) {
            residentIds.add(resident.getId());
        }
        if (admins != 1 || !studentIds.equals(residentIds)) {
            throw new IOException("Account and resident records are inconsistent.");
        }
    }

    private static void requireColumns(String[] parts, int expected) {
        if (parts.length != expected) {
            throw new IllegalArgumentException("Wrong number of fields.");
        }
    }

    private static int positiveId(String text) {
        int id = Integer.parseInt(text);
        if (id <= 0 || id == Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid record ID.");
        }
        return id;
    }

    private static String optional(Object value) {
        return value == null ? "-" : value.toString();
    }

    private static LocalDate parseDate(String value) {
        return value.equals("-") ? null : LocalDate.parse(value);
    }
}
