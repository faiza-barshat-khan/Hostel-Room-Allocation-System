package hostel;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Function;
import javafx.application.Application;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

/** JavaFX view and controller. All business rules are in Hostel. */
public class HostelManagementSystem extends Application {
    private final StorageManager storage = new StorageManager(Path.of("data", "hostel.txt"));
    private Hostel hostel;
    private String loadError;
    private Label status;
    private TableView<Resident> residentTable;
    private TableView<Room> roomTable;
    private TableView<RoomAllocation> historyTable;
    private TableView<Map.Entry<String, RoomType>> requestTable;
    private TextField residentSearch;
    private TextField roomSearch;
    private CheckBox availableOnly;
    private Label summary;

    public static void main(String[] args) { launch(args); }

    @Override public void init() {
        try {
            hostel = storage.load();
        } catch (IOException e) {
            loadError = e.getMessage();
        }
    }

    @Override public void start(Stage stage) {
        stage.setTitle("AUW Hostel Room Allocation System");
        if (loadError != null) {
            Label message = new Label("Could not load saved data. No changes will be saved.\n"
                    + loadError + "\nBack up data/hostel.txt before repairing it.");
            message.setWrapText(true);
            Button close = new Button("Close");
            close.setOnAction(e -> stage.close());
            VBox error = new VBox(15, message, close);
            error.setPadding(new Insets(20));
            stage.setScene(new Scene(error, 600, 200));
            stage.show();
            return;
        }
        status = new Label();
        residentTable = new TableView<>();
        roomTable = new TableView<>();
        historyTable = new TableView<>();
        requestTable = new TableView<>();
        residentSearch = new TextField();
        roomSearch = new TextField();
        availableOnly = new CheckBox("Available rooms only");
        summary = new Label();
        Label heading = new Label("AUW Hostel Room Allocation System");
        heading.setStyle("-fx-font-size: 21px; -fx-font-weight: bold;");
        VBox header = new VBox(7, heading, summary);
        header.setPadding(new Insets(16));
        header.setStyle("-fx-background-color: #e9eef5;");

        TabPane tabs = new TabPane(residentsTab(), roomsTab(), allocationsTab(), requestsTab());
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        status.setPadding(new Insets(12));
        status.setWrapText(true);
        BorderPane root = new BorderPane(tabs, header, null, status, null);
        refresh();
        status.setText("Ready. Data is saved automatically after changes and on normal exit.");
        stage.setScene(new Scene(root, 1000, 620));
        stage.setMinWidth(800);
        stage.setMinHeight(480);
        // If saving fails at close, keep the window open rather than silently losing changes.
        stage.setOnCloseRequest(event -> {
            try { storage.save(hostel); }
            catch (IOException e) {
                event.consume();
                showError("Could not save. Fix the storage problem before closing.\n" + e.getMessage());
            }
        });
        stage.show();
    }

    @Override public void stop() {
        if (hostel != null && loadError == null) {
            try { storage.save(hostel); }
            catch (IOException e) { System.err.println("Final save failed: " + e.getMessage()); }
        }
    }

    private Tab residentsTab() {
        TextField id = field("Student ID");
        TextField name = field("Student name");
        TextField contact = field("Phone or email (optional)");
        Button add = new Button("Register student");
        add.setOnAction(e -> perform("Student registered.", () -> {
            hostel.registerResident(new Resident(id.getText(), name.getText(), contact.getText()));
            id.clear(); name.clear(); contact.clear();
        }));
        Button delete = new Button("Delete selected student");
        delete.setOnAction(e -> perform("Student deleted.", () -> {
            Resident selected = residentTable.getSelectionModel().getSelectedItem();
            if (selected == null) throw new HostelException("Select a student in the table first.");
            hostel.deleteResident(selected.getId());
        }));
        residentTable.getColumns().add(column("Student ID", Resident::getId));
        residentTable.getColumns().add(column("Name", Resident::getName));
        residentTable.getColumns().add(column("Contact", Resident::getContact));
        residentTable.getColumns().add(column("Current room", r -> r.hasActiveRoom() ? r.getCurrentRoom().getRoomNo() : "Not allocated"));
        residentSearch.setPromptText("Search by ID, name or contact");
        residentSearch.setPrefWidth(290);
        residentSearch.textProperty().addListener((obs, oldValue, newValue) -> refreshResidents());
        return tab("Residents", new HBox(8, id, name, contact, add),
                new HBox(10, residentSearch, delete), residentTable,
                "Only students with no allocation history can be deleted.");
    }

    private Tab roomsTab() {
        TextField number = field("Room number");
        ComboBox<RoomType> type = roomTypes();
        Button add = new Button("Add room");
        add.setOnAction(e -> perform("Room added.", () -> {
            hostel.addRoom(Hostel.createRoom(type.getValue(), number.getText()));
            number.clear();
        }));
        Button delete = new Button("Delete selected room");
        delete.setOnAction(e -> perform("Room deleted.", () -> {
            Room selected = roomTable.getSelectionModel().getSelectedItem();
            if (selected == null) throw new HostelException("Select a room in the table first.");
            hostel.deleteRoom(selected.getRoomNo());
        }));
        roomTable.getColumns().add(column("Room", Room::getRoomNo));
        roomTable.getColumns().add(column("Type", r -> r.getType().name()));
        roomTable.getColumns().add(column("Capacity", r -> String.valueOf(r.getCapacity())));
        roomTable.getColumns().add(column("Occupied", r -> String.valueOf(r.getOccupiedCount())));
        roomTable.getColumns().add(column("Free beds", r -> String.valueOf(r.getAvailableBeds())));
        roomTable.getColumns().add(column("Fee/month (BDT)", r -> String.format("%.0f", r.calculateFee())));
        roomSearch.setPromptText("Search by room number or type");
        roomSearch.setPrefWidth(260);
        roomSearch.textProperty().addListener((obs, oldValue, newValue) -> refreshRooms());
        availableOnly.selectedProperty().addListener((obs, oldValue, newValue) -> refreshRooms());
        return tab("Rooms & Availability", new HBox(8, number, type, add),
                new HBox(10, roomSearch, availableOnly, delete), roomTable,
                "Fees per resident: Single 5000, Double 3500, Triple 2500 BDT. Only rooms without history may be deleted.");
    }

    private Tab allocationsTab() {
        TextField id = field("Student ID");
        TextField number = field("Room number");
        Button allocate = new Button("Allocate room");
        Button vacate = new Button("Vacate student's room");
        allocate.setOnAction(e -> perform("Room allocated.", () -> hostel.allocateRoom(id.getText(), number.getText())));
        vacate.setOnAction(e -> perform("Room vacated. History retained.", () -> hostel.vacateRoom(id.getText())));
        historyTable.getColumns().add(column("Allocation ID", a -> String.valueOf(a.getAllocationId())));
        historyTable.getColumns().add(column("Student ID", a -> a.getResident().getId()));
        historyTable.getColumns().add(column("Student", a -> a.getResident().getName()));
        historyTable.getColumns().add(column("Room", a -> a.getRoom().getRoomNo()));
        historyTable.getColumns().add(column("Allocated", a -> a.getAllocatedDate().toString()));
        historyTable.getColumns().add(column("Vacated", a -> a.getVacatedDate() == null ? "-" : a.getVacatedDate().toString()));
        historyTable.getColumns().add(column("Status", a -> a.getStatus().name()));
        return tab("Allocations & History", new HBox(8, id, number, allocate, vacate),
                new HBox(), historyTable, "Enter an existing student ID and room number. Vacating needs only the student ID.");
    }

    private Tab requestsTab() {
        TextField id = field("Student ID");
        ComboBox<RoomType> type = roomTypes();
        Button request = new Button("Submit / update request");
        Button cancel = new Button("Cancel request");
        request.setOnAction(e -> perform("Room request saved.", () -> hostel.requestRoom(id.getText(), type.getValue())));
        cancel.setOnAction(e -> perform("Request cancelled.", () -> hostel.cancelRequest(id.getText())));
        requestTable.getColumns().add(column("Student ID", Map.Entry::getKey));
        requestTable.getColumns().add(column("Requested type", entry -> entry.getValue().name()));
        return tab("Room Requests", new HBox(8, id, type, request, cancel), new HBox(),
                requestTable, "Requests are saved permanently until cancelled or fulfilled. Allocate the requested type, or update the request.");
    }

    private TextField field(String prompt) {
        TextField input = new TextField();
        input.setPromptText(prompt);
        input.setPrefWidth(165);
        return input;
    }

    private ComboBox<RoomType> roomTypes() {
        ComboBox<RoomType> box = new ComboBox<>();
        box.getItems().addAll(RoomType.values());
        box.setValue(RoomType.SINGLE);
        return box;
    }

    // One reusable method for table columns (no reflection or FXML needed).
    private <T> TableColumn<T, String> column(String title, Function<T, String> value) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setPrefWidth(125);
        return column;
    }

    private Tab tab(String title, HBox form, HBox tools, TableView<?> table, String note) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No records to display."));
        VBox.setVgrow(table, Priority.ALWAYS);
        Label guidance = new Label(note);
        guidance.setWrapText(true);
        VBox content = new VBox(12, form, tools, table, guidance);
        content.setPadding(new Insets(15));
        return new Tab(title, content);
    }

    private void refreshResidents() {
        String query = residentSearch.getText().trim().toLowerCase(java.util.Locale.ROOT);
        residentTable.getItems().clear();
        for (Resident r : hostel.getResidents()) {
            String searchable = r.getId() + " " + r.getName() + " " + r.getContact();
            if (searchable.toLowerCase(java.util.Locale.ROOT).contains(query)) residentTable.getItems().add(r);
        }
    }

    private void refreshRooms() {
        String query = roomSearch.getText().trim().toLowerCase(java.util.Locale.ROOT);
        roomTable.getItems().clear();
        for (Room r : availableOnly.isSelected() ? hostel.getAvailableRooms() : hostel.getRooms()) {
            if ((r.getRoomNo() + " " + r.getType()).toLowerCase(java.util.Locale.ROOT).contains(query)) roomTable.getItems().add(r);
        }
    }

    private void refresh() {
        refreshResidents();
        refreshRooms();
        historyTable.getItems().setAll(hostel.getHistory());
        requestTable.getItems().setAll(hostel.getPendingRequests().entrySet());
        int freeBeds = 0;
        for (Room r : hostel.getRooms()) freeBeds += r.getAvailableBeds();
        summary.setText("Students: " + hostel.getResidents().size() + "    |    Rooms: " + hostel.getRooms().size()
                + "    |    Free beds: " + freeBeds + "    |    Pending requests: " + hostel.getPendingRequests().size());
    }

    // A small interface lets every button share the same exception-handling code.
    @FunctionalInterface
    private interface Action { void run() throws HostelException; }

    private void perform(String success, Action action) {
        try {
            action.run();
            refresh();
            try {
                storage.save(hostel);
                status.setText(success + " Saved.");
            } catch (IOException e) {
                status.setText(success + " NOT saved. Changes remain in memory.");
                showError("Changes made, but saving failed: " + e.getMessage());
            }
        } catch (HostelException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Hostel system");
        alert.setHeaderText("Action could not be completed");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
