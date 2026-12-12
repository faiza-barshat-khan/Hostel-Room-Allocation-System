package hostel;

import java.io.IOException;
import java.nio.file.Path;
import javafx.scene.Node;
import javafx.geometry.Pos;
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
    private final PortalStorageManager storage = new PortalStorageManager(Path.of("data", "hostel_v2.txt"));
    private AccountRegistry accounts;
    private Stage stage;
    private Hostel hostel;
    private String loadError;
    private Label status;
    private TableView<Resident> residentTable;
    private TableView<Room> roomTable;
    private TableView<RoomAllocation> historyTable;
    private TableView<RoomRequest> requestTable;
    private TextField residentSearch;
    private TextField roomSearch;
    private CheckBox availableOnly;
    private Label summary;

    public static void main(String[] args) { launch(args); }

    @Override public void init() {
        try {
            PortalStorageManager.Snapshot snapshot = storage.load();
            hostel = snapshot.hostel();
            accounts = snapshot.accounts();
        } catch (IOException e) {
            loadError = e.getMessage();
        }
    }

    @Override public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("AUW Hostel Room Allocation System");
        if (loadError != null) {
            Label message = new Label("Could not load saved data. No changes will be saved.\n"
                    + loadError + "\nBack up data/hostel_v2.txt before repairing it.");
            message.setWrapText(true);
            Button close = new Button("Close");
            close.setOnAction(e -> stage.close());
            VBox error = new VBox(15, message, close);
            error.setPadding(new Insets(20));
            stage.setScene(new Scene(error, 600, 200));
            stage.show();
            return;
        }
        stage.setMinWidth(800);
        stage.setMinHeight(480);
        stage.setOnCloseRequest(event -> {
            if (!accounts.hasAdmin()) return;
            try { storage.save(hostel, accounts); }
            catch (IOException e) {
                event.consume();
                showError("Could not save. Fix the storage problem before closing.\n" + e.getMessage());
            }
        });
        showHome();
        stage.show();
    }

    // One local administrator is created on the first launch.
    private void showHome() {
        accounts.logout();
        if (!accounts.hasAdmin()) {
            PasswordField password = passwordField("Choose admin password (8+ characters)");
            PasswordField confirm = passwordField("Confirm password");
            Button create = new Button("Create administrator");
            create.setOnAction(e -> {
                try {
                    if (!password.getText().equals(confirm.getText()))
                        throw new HostelException("Passwords do not match.");
                    accounts.initializeAdmin(password.getText());
                    storage.save(hostel, accounts);
                    showHome();
                } catch (HostelException | IllegalArgumentException | IOException ex) {
                    // If initialization succeeded but saving failed, allow normal login
                    // and retry saving at the next operation or close.
                    showError(ex.getMessage());
                    if (accounts.hasAdmin()) showHome();
                }
            });
            showPage("First-time administrator setup", new Label("Create the local admin account before student registration. Username: admin"), password, confirm, create);
            return;
        }
        Button student = new Button("Student Portal");
        student.setOnAction(e -> showLogin(UserRole.STUDENT));
        Button admin = new Button("Administrator Portal");
        admin.setOnAction(e -> showLogin(UserRole.ADMIN));
        Button register = new Button("New student registration");
        register.setOnAction(e -> showRegistration());
        showPage("AUW Hostel Room Allocation System", new Label("Choose your portal"), student, admin, register,
                new Label("Local desktop application | Example hostel fees"));
    }

    private PasswordField passwordField(String prompt) {
        PasswordField field = new PasswordField();
        field.setPromptText(prompt);
        field.setMaxWidth(330);
        return field;
    }

    private void showPage(String title, Node... nodes) {
        Label heading = new Label(title);
        heading.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        VBox page = new VBox(16, heading);
        page.getChildren().addAll(nodes);
        page.setAlignment(Pos.CENTER);
        page.setPadding(new Insets(25));
        page.setStyle("-fx-background-color: #e9eef5;");
        stage.setScene(new Scene(page, 1000, 620));
    }

    private Button backButton() {
        Button back = new Button("Back to welcome screen");
        back.setOnAction(e -> showHome());
        return back;
    }

    private void showLogin(UserRole role) {
        accounts.logout();
        TextField id = field("Student ID");
        id.setMaxWidth(330);
        if (role == UserRole.ADMIN) {
            id.setText("admin");
            id.setEditable(false);
        }
        PasswordField password = passwordField("Password");
        Button login = new Button("Log in");
        login.setOnAction(e -> {
            try {
                accounts.login(id.getText(), password.getText(), role);
                password.clear();
                if (role == UserRole.ADMIN) showAdmin();
                else showStudent();
            } catch (HostelException ex) { showError(ex.getMessage()); }
        });
        showPage(role == UserRole.ADMIN ? "Administrator login" : "Student login", id, password, login, backButton());
    }

    private void showRegistration() {
        accounts.logout();
        TextField id = field("Student ID");
        TextField name = field("Full name");
        TextField contact = field("Phone or email (optional)");
        id.setMaxWidth(330); name.setMaxWidth(330); contact.setMaxWidth(330);
        PasswordField password = passwordField("Password (8+ characters)");
        PasswordField confirm = passwordField("Confirm password");
        Button register = new Button("Register");
        register.setOnAction(e -> {
            try {
                if (!password.getText().equals(confirm.getText()))
                    throw new HostelException("Passwords do not match.");
                accounts.registerStudent(hostel, id.getText(), name.getText(), contact.getText(), password.getText());
                try { storage.save(hostel, accounts); }
                catch (IOException ex) { showError("Account created in memory but NOT saved. " + ex.getMessage()); }
                showLogin(UserRole.STUDENT);
            } catch (HostelException | IllegalArgumentException ex) { showError(ex.getMessage()); }
        });
        showPage("Student registration", id, name, contact, password, confirm, register, backButton());
    }

    private void showStudent() throws HostelException {
        String id = accounts.requireRole(UserRole.STUDENT).getUserId();
        Resident resident = hostel.findResident(id);
        Label title = new Label("Student dashboard | " + resident.getName() + " (" + id + ")");
        title.setStyle("-fx-font-size: 21px; -fx-font-weight: bold;");
        Label current = new Label(resident.hasActiveRoom()
                ? "Current room: " + resident.getCurrentRoom().getRoomNo() + " | " + resident.getCurrentRoom().getType()
                    + " | BDT " + String.format("%.0f", resident.getCurrentRoom().calculateFee()) + " per month"
                : "Current room: Not allocated");
        Button logout = new Button("Log out");
        logout.setOnAction(e -> showHome());
        VBox header = new VBox(8, title, current, logout);
        header.setPadding(new Insets(16));
        header.setStyle("-fx-background-color: #e9eef5;");

        TableView<Room> available = new TableView<>();
        available.getColumns().add(column("Room", Room::getRoomNo));
        available.getColumns().add(column("Type", r -> r.getType().name()));
        available.getColumns().add(column("Capacity", r -> String.valueOf(r.getCapacity())));
        available.getColumns().add(column("Free beds", r -> String.valueOf(r.getAvailableBeds())));
        available.getColumns().add(column("Fee/month (BDT)", r -> String.format("%.0f", r.calculateFee())));
        available.getItems().setAll(hostel.getAvailableRooms());
        Tab roomTab = tab("Available rooms", new HBox(), new HBox(), available, "Fees are illustrative, per resident per month.");

        TableView<RoomRequest> requests = new TableView<>();
        addRequestColumns(requests);
        requests.getItems().setAll(hostel.getStudentRequests(id));
        ComboBox<RoomType> type = roomTypes();
        RoomType pending = hostel.getPendingRequests().get(id);
        if (pending != null) type.setValue(pending);
        Button submit = new Button("Submit / update request");
        Button cancel = new Button("Cancel pending request");
        submit.setOnAction(e -> studentAction("Request submitted.", () ->
                hostel.requestRoom(accounts.requireRole(UserRole.STUDENT).getUserId(), type.getValue())));
        cancel.setOnAction(e -> studentAction("Request cancelled.", () ->
                hostel.cancelRequest(accounts.requireRole(UserRole.STUDENT).getUserId())));
        Tab requestTab = tab("My requests", new HBox(8, type, submit, cancel), new HBox(), requests,
                "Only pending requests can be updated or cancelled. Approval occurs when a room is allocated.");

        TableView<RoomAllocation> allocations = new TableView<>();
        allocations.getColumns().add(column("Allocation ID", a -> String.valueOf(a.getAllocationId())));
        allocations.getColumns().add(column("Room", a -> a.getRoom().getRoomNo()));
        allocations.getColumns().add(column("Allocated", a -> a.getAllocatedDate().toString()));
        allocations.getColumns().add(column("Vacated", a -> a.getVacatedDate() == null ? "-" : a.getVacatedDate().toString()));
        allocations.getColumns().add(column("Status", a -> a.getStatus().name()));
        for (RoomAllocation a : hostel.getHistory()) {
            if (a.getResident().getId().equals(id)) allocations.getItems().add(a);
        }
        Tab history = tab("My allocations", new HBox(), new HBox(), allocations, "Only your own allocation history is shown.");
        TabPane tabs = new TabPane(roomTab, requestTab, history);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getSelectionModel().select(requestTab);
        stage.setScene(new Scene(new BorderPane(tabs, header, null, null, null), 1000, 620));
    }

    private void studentAction(String message, Action action) {
        try {
            accounts.requireRole(UserRole.STUDENT);
            action.run();
            try { storage.save(hostel, accounts); }
            catch (IOException ex) { showError("Change made but NOT saved: " + ex.getMessage()); showStudent(); return; }
            Alert info = new Alert(Alert.AlertType.INFORMATION, message + " Saved.");
            info.setHeaderText(null);
            info.showAndWait();
            showStudent();
        } catch (HostelException | IllegalArgumentException ex) { showError(ex.getMessage()); }
    }

    private void showAdmin() throws HostelException {
        accounts.requireRole(UserRole.ADMIN);
        status = new Label();
        residentTable = new TableView<>();
        roomTable = new TableView<>();
        historyTable = new TableView<>();
        requestTable = new TableView<>();
        residentSearch = new TextField();
        roomSearch = new TextField();
        availableOnly = new CheckBox("Available rooms only");
        summary = new Label();
        Label heading = new Label("Administrator dashboard");
        heading.setStyle("-fx-font-size: 21px; -fx-font-weight: bold;");
        Button logout = new Button("Log out");
        logout.setOnAction(e -> showHome());
        VBox header = new VBox(7, heading, summary, logout);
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

    }

    private Tab residentsTab() {
        TextField id = field("Student ID");
        TextField name = field("Student name");
        TextField contact = field("Phone or email (optional)");
        PasswordField password = passwordField("Temporary password (8+)");
        password.setPrefWidth(175);
        Button add = new Button("Register student");
        add.setOnAction(e -> perform("Student registered.", () -> {
            accounts.registerStudent(hostel, id.getText(), name.getText(), contact.getText(), password.getText());
            id.clear(); name.clear(); contact.clear(); password.clear();
        }));
        Button delete = new Button("Delete selected student");
        delete.setOnAction(e -> perform("Student deleted.", () -> {
            Resident selected = residentTable.getSelectionModel().getSelectedItem();
            if (selected == null) throw new HostelException("Select a student in the table first.");
            accounts.deleteStudent(hostel, selected.getId());
        }));
        residentTable.getColumns().add(column("Student ID", Resident::getId));
        residentTable.getColumns().add(column("Name", Resident::getName));
        residentTable.getColumns().add(column("Contact", Resident::getContact));
        residentTable.getColumns().add(column("Current room", r -> r.hasActiveRoom() ? r.getCurrentRoom().getRoomNo() : "Not allocated"));
        residentSearch.setPromptText("Search by ID, name or contact");
        residentSearch.setPrefWidth(290);
        residentSearch.textProperty().addListener((obs, oldValue, newValue) -> refreshResidents());
        return tab("Residents", new HBox(8, id, name, contact, password, add),
                new HBox(10, residentSearch, delete), residentTable,
                "Only students with no allocation or request history can be deleted.");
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
        TextField room = field("Room number");
        Button approve = new Button("Approve & allocate");
        Button reject = new Button("Reject selected request");
        approve.setOnAction(e -> perform("Request approved and room allocated.", () -> {
            RoomRequest selected = selectedPendingRequest();
            hostel.allocateRoom(selected.getStudentId(), room.getText());
            room.clear();
        }));
        reject.setOnAction(e -> perform("Request rejected.", () -> {
            RoomRequest selected = selectedPendingRequest();
            hostel.rejectRequest(selected.getStudentId());
        }));
        addRequestColumns(requestTable);
        return tab("Room Requests", new HBox(8, room, approve, reject), new HBox(), requestTable,
                "Select a pending request. To approve, enter an available room of the requested type. All request history is retained.");
    }

    private RoomRequest selectedPendingRequest() throws HostelException {
        RoomRequest request = requestTable.getSelectionModel().getSelectedItem();
        if (request == null || !request.isPending()) throw new HostelException("Select a pending request first.");
        return request;
    }

    private void addRequestColumns(TableView<RoomRequest> table) {
        table.getColumns().add(column("Request ID", r -> String.valueOf(r.getRequestId())));
        table.getColumns().add(column("Student ID", RoomRequest::getStudentId));
        table.getColumns().add(column("Room type", r -> r.getRoomType().name()));
        table.getColumns().add(column("Submitted", r -> r.getSubmittedDate().toString()));
        table.getColumns().add(column("Status", r -> r.getStatus().name()));
        table.getColumns().add(column("Decision", r -> r.getDecisionDate() == null ? "-" : r.getDecisionDate().toString()));
        table.getColumns().add(column("Allocation ID", r -> r.getAllocationId() == null ? "-" : r.getAllocationId().toString()));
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
        requestTable.getItems().setAll(hostel.getRequestHistory());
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
            accounts.requireRole(UserRole.ADMIN);
            action.run();
            refresh();
            try {
                storage.save(hostel, accounts);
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
