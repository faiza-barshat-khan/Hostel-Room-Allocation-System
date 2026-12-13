
# AUW Hostel Room Allocation System

## Project Overview

A Java-based desktop application developed for CSCI 2002 — Object Oriented Programming at Asian University for Women built by Faiza Barshat Khan and Spriha Barua.

The system provides separate student and administrator portals for managing hostel accommodation, room requests, room allocations and availability.

## Technologies Used

- Java (JDK 21)
- JavaFX 21
- Eclipse IDE
- Java Collections Framework
- Java File I/O
- GitHub

## Student Portal

- Student registration
- Password-based login and logout
- View room availability and monthly fees
- Submit, update and cancel room requests
- Track request status
- View current room allocation
- View personal allocation history

## Administrator Portal

- Password-protected administrator login
- Manage student records
- Add and manage rooms
- Monitor room availability
- Review pending room requests
- Approve and allocate rooms
- Reject room requests
- Vacate allocated rooms
- View request and allocation history

## Room Types

| Room Type | Capacity | Monthly Fee (BDT) |
|---|---:|---:|
| Single | 1 | 5000 |
| Double | 2 | 3500 |
| Triple | 3 | 2500 |

The fees are illustrative values for this academic project,
not official AUW hostel fees.

## OOP Concepts Implemented

- Encapsulation
- Inheritance
- Abstraction
- Runtime polymorphism
- Constructor overloading
- Interfaces
- Association
- Enumerations
- Exception handling
- Collections
- Separation of concerns

## Project Structure

    src/hostel/
        Application source files
    tests/hostel/
        Automated test classes
    data/
        Local application data (generated at runtime)
    README.md

## Authentication

Student and administrator accounts have separate roles.

Passwords are protected using PBKDF2WithHmacSHA256,
random salts and password hashes rather than being
stored as plain text.

## Data Persistence

The enhanced application stores accounts, residents,
rooms, requests and allocation history in:

    data/hostel_v2.txt

Data is restored when the application restarts.
Login sessions are not retained after restarting.

Local data files are excluded from the repository.

## How to Run

1. Install JDK 21.
2. Install Eclipse IDE and JavaFX SDK 21.
3. Download or clone this repository.
4. Create a Java project in Eclipse and add the src
   folder as its source folder.
5. Add the JavaFX JAR files to the Java Build Path.
6. Open Run Configurations and select the Java
   Application configuration.
7. Set the main class to:

       hostel.HostelManagementSystem

8. Add the following VM arguments, replacing the
   example path with your JavaFX SDK library path:

       --module-path "C:\path\to\javafx-sdk\lib" --add-modules javafx.controls

9. Run the application.
10. On first launch, create an administrator password.

The administrator username is admin.

Students can create accounts using the registration
option on the welcome screen.

## Testing

The enhanced backend passed 58 automated checks
during development:

- Authentication: 10/10
- Account management: 13/13
- Room request lifecycle: 15/15
- Request integration: 20/20

Manual GUI testing also covered student registration,
login, request submission, approval, rejection,
cancellation, room vacation and data persistence.

The original BackendTest is retained for historical
regression testing and may require updates for the
enhanced request and storage behaviour.

## Limitations and Future Improvements

- The application operates locally on a single computer.
- File-based storage is used instead of a database.
- There is no university identity verification service.
- Local authentication is intended for an academic
  prototype, not production-grade security.
- Future versions could support network access,
  centralized databases and university authentication.

## Academic Information

University: Asian University for Women

Department: Computer Science

Course: CSCI 2002 — Object Oriented Programming

Instructor: Nanziba Basnin

Developed as an undergraduate group project.
