# Hostel Room Allocation System — CSCI 2002

Revised team working version. Java + JavaFX; no database, Maven, FXML, Scene Builder, or external libraries besides JavaFX. The original console version is replaced, not merged. Do not mix the original 20 files with these files.

## 1. Setup in Eclipse (Windows)

Both teammates should use the same Java and JavaFX versions. Recommended: JDK 21 and JavaFX SDK 21 (Windows x64 if your machine is x64). If your instructor requires another version, follow that instead and adjust the project's JDK and JavaFX SDK to compatible versions. JDK 21: https://adoptium.net/temurin/releases/ ; JavaFX: https://gluonhq.com/products/javafx/ ; official setup guide: https://openjfx.io/openjfx-docs/ .

1. Download/extract the ZIP. Keep the entire `HostelRoomAllocation` folder together. Do not open individual source files as standalone projects.
2. Install JDK 21. In Eclipse go to Window > Preferences > Java > Installed JREs > Add > Standard VM. Select the JDK folder (not its bin folder). Tick it as default. Check Java > Installed JREs > Execution Environments > JavaSE-21 and select the installed JDK.
3. Download the JavaFX SDK 21 for your operating system, extract it to a stable folder. For example `C:\javafx-sdk-21.0.x` (use the real version folder on your own computer). The `lib` folder must contain `javafx.controls.jar` and other JavaFX JARs.
4. In Eclipse select File > Import > General > Existing Projects into Workspace. Choose the extracted `HostelRoomAllocation` folder as the root directory. Select the project and Finish.
5. Right-click the project > Properties > Java Build Path > Libraries. Select **Classpath**, then Add External JARs. Select all `.jar` files from the JavaFX SDK `lib` folder. Apply and Close. This is a non-modular project: no `module-info.java` is needed.
6. In Package Explorer, open `src > hostel > HostelManagementSystem.java`. Right-click > Run As > Run Configurations (or use Run > Run Configurations). Under Java Application create/select a configuration for project `HostelRoomAllocation`, main class `hostel.HostelManagementSystem`.
7. Under Arguments > VM arguments (NOT Program arguments), enter:

   ```text
   --module-path "C:\javafx-sdk-21.0.x\lib" --add-modules javafx.controls
   ```

   Replace the example path with your exact JavaFX `lib` path. Set Working directory to the project folder (the default for a Java Application is usually the project). Under JRE select JDK 21. Apply > Run.
8. If a JavaFX import is red, check step 5. If `JavaFX runtime components are missing` or `Module javafx.controls not found`, check step 7. If a class version error occurs, check the actual JDK and JavaFX versions. Use Project > Clean after fixing dependencies.

JavaFX must be installed separately on each computer. Do not upload SDK folders, compiled classes, or live student information to GitHub. Each computer has its own local data, not a shared database.

## 2. How to use the application

Starts empty on purpose; create your own sample records. Suggested fictional demo:

- Rooms & Availability: add room 101 SINGLE, 201 DOUBLE, 301 TRIPLE. Fees are per resident per month: 5000, 3500, 2500 BDT. These are example fees, not official AUW fees.
- Residents: register S001 (A Student), S002 (B Student), S003 (C Student), and S004 (D Student). Contact is optional.
- Room Requests: submit S001 / SINGLE. Close and reopen to verify it persists.
- Allocations & History: allocate S001 / 101. The pending request clears. Try S002 / 101: a full-room exception is shown. Try S001 / 201: a duplicate allocation is rejected.
- Allocate S002 / 201. Vacate S001 by entering S001 (room number not required). Check room 101 is available and the allocation still appears as VACATED.
- Search in Residents or Rooms & Availability. Select a never-allocated student or room and click Delete. Records with any allocation history cannot be deleted; this protects history. Cancel requests or change their type if needed.
- Close and reopen. Student records, rooms, pending requests, active and past allocations should remain. Check that room occupancy is correct.

## 3. File structure and OOP concepts

| File | Responsibility |
| --- | --- |
| Resident.java | Student data, private fields, guarded name setter, active room reference |
| Room.java | Abstract parent, occupancy and capacity; implements Comparable<Room> for sorting |
| SingleRoom.java, DoubleRoom.java, TripleRoom.java | Inherit Room and override type/fee methods (runtime polymorphism) |
| RoomType.java, AllocationStatus.java | Enums for fixed values |
| RoomAllocation.java | Student-room relationship, start/end dates, ACTIVE/VACATED history |
| Hostel.java | Business logic, LinkedHashMap/List collections, validation, allocation, requests, deletion |
| HostelException.java | General checked business-rule exception |
| RoomFullException.java | Specific checked exception extending HostelException |
| StorageManager.java | Reads/writes a text snapshot with Java NIO file handling |
| HostelManagementSystem.java | JavaFX tabs, tables, buttons, search, controller and lifecycle |
| tests/hostel/BackendTest.java | Independent automated tests (not part of the application's runtime) |

Two custom exception classes instead of eight (the original had seven specialized exceptions and one parent class). Invalid blank inputs use Java's IllegalArgumentException; file problems use IOException. The UI catches these and shows understandable messages. `Comparable<Room>` is a real interface used by `Collections.sort`; the UI also uses a small Action functional interface to avoid repetitive try/catch code. `calculateFee()` and `getType()` are overridden by each room type. `Hostel` does not know about the UI or file system.

The application's `init()` loads data, `start()` creates the UI, `stop()` saves data; successful changes also save automatically. A temporary file is written before replacing the saved file. If loading fails, the GUI displays an error and does not overwrite the damaged file. Data is saved in `data/hostel.txt` relative to the working directory, with tab-separated fields. It is intentionally a new format, not compatible with the old CSV files. Keep a backup of old data; do not copy old CSVs into this project expecting them to load. The app is local, single-user, and does not implement login or networking. Room requests require the chosen type; change or cancel the request if a different type is needed. IDs are case-sensitive; search filters are case-insensitive.

## 4. Testing

Backend test results are in `BACKEND_TEST_RESULTS.txt`. The backend compiled with `javac --release 17` using JDK 21 and all 35 checks passed. JavaFX is not installed in the assistant's execution environment, so the GUI was not compiled or run there. Both teammates should compile and run it in Eclipse and record actual UI test results before submission.

In Eclipse, right-click `tests > hostel > BackendTest.java` > Run As > Java Application. It uses a separate temporary test file; it does not touch your actual application data. You can also run the backend test without JavaFX from PowerShell in the project root:

```powershell
New-Item -ItemType Directory -Force backend-out | Out-Null
$files = Get-ChildItem src\hostel\*.java | Where-Object Name -ne 'HostelManagementSystem.java' | ForEach-Object FullName
javac --release 17 -d backend-out $files tests\hostel\BackendTest.java
java -cp backend-out hostel.BackendTest
```

For the report, capture actual screenshots of major features, validation errors and restart persistence. Do not report GUI tests as passed until you perform them yourselves.

## 5. Work plan for both teammates

1. Import and run this revised version on both computers. Keep the old version separate as a backup.
2. Test the demo workflow above. Agree on any real bugs or UI changes before editing; avoid adding unnecessary features.
3. Divide work: one teammate handles model/business logic/storage, the other UI/testing. Both learn the complete workflow, exception handling and OOP concepts.
4. Once the app is verified, create a shared GitHub repository containing code and README; exclude data and bin. Check course AI policy and acknowledge AI assistance and external sources as required. Never submit real students' details.
5. Prepare the report using the instructor's template: introduction, design/UML, implementation/OOP, testing/screenshots, actual challenges, conclusion, repository link and references. Confirm proposal instructions/deadline separately.
6. Prepare a presentation within 15 minutes: both speak, show the live demo and practice Q&A. Do not claim tests or work you did not personally verify.
