# RAILGUARD – Railway Reservation & Seat Management System

> **A Core Java & Object-Oriented Programming (OOP) Academic Project**  
> Designed for College Examinations, Practical Demonstrations, and Viva Voce.

---

## 1. Project Overview

**RAILGUARD** is a fully functional, production-styled railway reservation and seat management system developed strictly in **Core Java** and modern **HTML5/CSS3/JavaScript**. 

Unlike typical static student mockups, RailGuard is a **real, responsive full-stack software application** that enforces strict railway seat management invariants, prevents overbooking, handles multi-passenger bookings under a single 10-digit PNR, calculates ticket fares dynamically, and supports zero-leakage cancellations with automatic seat restorations.

It utilizes Java's built-in `com.sun.net.httpserver.HttpServer` (Java SE Standard Library) to bridge the frontend UI with the Java business logic **without requiring external frameworks like Spring Boot, Hibernate, Node.js, or external relational databases**.

---

## 2. Key Features

- **Live Fleet & Seat Inventory Dashboard**: Real-time KPI statistics tracking total operational trains, total coach capacity, available seats, booked seats, and confirmed vs. cancelled tallies.
- **Bi-Directional Route Search**: Case-insensitive search between source and destination stations (e.g., Delhi, Chandigarh, Amritsar, Lucknow, Jaipur, Varanasi) with quick route filters and station swapping.
- **Seat Availability Invariants**: Dynamically checks remaining seats (`0 <= availableSeats <= totalSeats`). Prevents overbooking and rejects requests exceeding coach capacity.
- **Multi-Passenger Booking Under Single PNR**: Books 1 to 6 passengers together under a single unique 10-digit PNR. Guarantees that either all passengers are confirmed together or none are (atomic reservation).
- **Transparent Fare Calculation**: Simple, viva-explainable formula: `Total Fare = Fare per Passenger × Number of Passengers`.
- **Unique 10-Digit PNR Generation**: Generates 10-digit Indian Railway-style PNRs (e.g., `6814927351`) with duplicate detection against existing reservations.
- **Official E-Ticket Generation**: Displays a realistic, printable e-ticket with passenger manifests, journey timelines, fare breakdowns, and simulated barcodes.
- **Instant PNR Enquiry**: Rapid search to look up reservation details and live passenger status at any time.
- **Robust Cancellation & Seat Restoration**: Two-step cancellation that marks the booking `CANCELLED` and restores coach seats exactly once. Strictly blocks repeated cancellation attempts.
- **Booking Audit Ledger (History)**: Full chronological record of all bookings. Retains cancelled reservations for auditing without data loss.
- **Dual Interface Modes**:
  1. **Executive Web Dashboard**: Accessible at `http://localhost:8080`.
  2. **Interactive Console CLI**: Menu-driven terminal interface (Options 1–9) for traditional lab evaluations.
- **Simple File Persistence**: Saves bookings into a transparent, delimited file (`data/bookings.txt`) using Core Java `BufferedReader` and `BufferedWriter`, automatically restoring seat state on application restart.

---

## 3. Technology Stack & Constraints

| Component | Technology | Rationale |
|---|---|---|
| **Language** | Java (JDK 11, 17, 21, or 26) | Standard platform for college computer science curriculum |
| **Backend Architecture** | Core Java OOP (`railguard` package) | Pure OOP without external dependencies |
| **Web Server** | `com.sun.net.httpserver.HttpServer` | Built directly into standard Java SE; requires zero JAR files |
| **Data Collections** | `ArrayList<Train>`, `ArrayList<Booking>`, `ArrayList<Passenger>` | Demonstrates dynamic memory allocation and collection traversal |
| **File Persistence** | `FileReader`, `BufferedReader`, `FileWriter`, `BufferedWriter` | Straightforward delimiter-based file persistence |
| **Frontend UI** | HTML5, CSS3, Vanilla JavaScript | Responsive, navy/orange railway UI with minimal DOM manipulation |
| **External Libraries** | **NONE (Zero JARs, No Maven/Gradle)** | 100% Core Java viva compliance |

---

## 4. Object-Oriented Programming (OOP) Concepts Implemented

1. **Classes and Objects**: Model real-world railway entities (`Train`, `Passenger`, `Booking`, `RailwayService`).
2. **Encapsulation**: All class attributes are `private` or `final`. State is accessed and mutated exclusively through validated public getters and setters.
3. **Abstraction**: 
   - `Person.java` is an `abstract class` with abstract methods `getRole()` and `displayDetails()`.
   - `Bookable.java` is an `interface` defining the contract for inventory reservation (`bookSeats`, `cancelSeats`).
4. **Inheritance**: `Passenger extends Person` inherits `name` and `age` while adding `gender` and passenger validation logic.
5. **Polymorphism**:
   - **Method Overriding**: Subclass `Passenger` overrides `getRole()`, `displayDetails()`, and `toString()`.
   - **Method Overloading**: `RailwayService.calculateFare(double fare, int count)` and `RailwayService.calculateFare(Train train, int count)`.
6. **Composition**: A `Booking` object has-a `Train` and has-a `ArrayList<Passenger>`.
7. **Thread Safety & Invariant Guards**: Synchronized methods on `Train` and `Booking` enforce seat boundaries (`availableSeats >= 0` and `availableSeats <= totalSeats`).
8. **Exception Handling**: Graceful error handling using standard Java exceptions (`IllegalArgumentException`, `IllegalStateException`, `IOException`) with user-friendly error banners.

---

## 5. System Architecture & UML Class Diagram

```
                 +--------------------------+
                 |       <<interface>>      |
                 |         Bookable         |
                 +--------------------------+
                 | +bookSeats(int): boolean |
                 | +cancelSeats(int):boolean|
                 | +getAvailableSeats(): int|
                 | +getTotalSeats(): int    |
                 +--------------------------+
                              ^
                              | implements
+-----------------------+     |     +-----------------------------------------+
|     <<abstract>>      |     |     |                  Train                  |
|        Person         |     |     +-----------------------------------------+
+-----------------------+     |     | - trainNumber: String                   |
| - name: String        |     |     | - trainName: String                     |
| - age: int            |     |     | - source: String                        |
+-----------------------+     |     | - destination: String                   |
| + getRole(): String   |     |     | - departureTime: String                 |
| + displayDetails(): void    |     | - arrivalTime: String                   |
+-----------------------+     |     | - farePerPassenger: double              |
            ^                 |     | - totalSeats: int                       |
            | extends         |     | - availableSeats: int                   |
+-----------------------+     |     +-----------------------------------------+
|       Passenger       |     |     | + bookSeats(int): boolean               |
+-----------------------+     |     | + cancelSeats(int): boolean             |
| - gender: String      |     |     | + hasAvailableSeats(int): boolean       |
+-----------------------+     |     +-----------------------------------------+
| + validate(): boolean |     |                          ^
| + getRole(): String   |     |                          | 1 (has-a)
| + displayDetails(): void    |                          |
+-----------------------+     |             +------------+------------+
            ^                 |             |         Booking         |
            | * (list)        |             +-------------------------+
            +-------------------------------+ - pnrNumber: String     |
                                            | - train: Train          |
                                            | - passengers: ArrayList |
                                            | - numberOfSeats: int    |
                                            | - totalFare: double     |
                                            | - bookingStatus: String |
                                            | - bookingDate: String   |
                                            +-------------------------+
                                            | + cancel(): boolean     |
                                            | + displayTicketDetails()|
                                            +-------------------------+
```

---

## 6. Project Directory Structure

```
g:\SEMESTER-3\JAVA PROJECT\
├── bin\                           # Compiled bytecode (.class files)
│   └── railguard\
│       ├── Bookable.class
│       ├── Booking.class
│       ├── Main.class
│       ├── Passenger.class
│       ├── Person.class
│       ├── RailGuardHttpTest.class
│       ├── RailGuardServer.class
│       ├── RailGuardTest.class
│       ├── RailwayService.class
│       ├── SimpleFileStorage.class
│       └── Train.class
├── data\                          # Delimited persistence file
│   └── bookings.txt
├── src\                           # Core Java Source Code
│   └── railguard\
│       ├── Bookable.java          # Interface for reservation operations
│       ├── Booking.java           # Reservation model with PNR & status
│       ├── Main.java              # Entry point (Server + Console CLI)
│       ├── Passenger.java         # Passenger model extending Person
│       ├── Person.java            # Abstract parent class
│       ├── RailGuardHttpTest.java # Automated HTTP Integration Tests
│       ├── RailGuardServer.java   # Lightweight built-in HTTP server
│       ├── RailGuardTest.java     # 17 Automated Invariant Tests
│       ├── RailwayService.java    # Core business logic service
│       ├── SimpleFileStorage.java # Core Java file I/O persistence
│       └── Train.java             # Train inventory & seat manager
├── web\                           # Modern Web Dashboard Frontend
│   ├── app.js                     # Vanilla JavaScript API client
│   ├── index.html                 # Semantic HTML5 dashboard
│   └── style.css                  # Executive Navy & Orange styling
├── compile.bat                    # One-click Windows compile batch script
├── run.bat                        # One-click application launcher batch
├── run_tests.bat                  # One-click test suite runner
├── run.ps1                        # PowerShell execution script
├── README.md                      # Comprehensive project documentation
└── VIVA_QUESTIONS.md              # 30+ Core Java Viva Questions & Answers
```

---

## 7. How to Compile & Run the Project

### Prerequisites
- Any standard Java Development Kit (JDK 11 or higher). Verify with:
  ```bash
  javac -version
  java -version
  ```

### Method 1: One-Click Batch Script (Recommended for Windows)
Simply double-click:
```bash
run.bat
```
or run from PowerShell:
```powershell
.\run.ps1
```

### Method 2: Manual Terminal Commands
1. **Compile all source files**:
   ```bash
   javac -d bin src/railguard/*.java
   ```
2. **Launch the application**:
   ```bash
   java -cp bin railguard.Main
   ```
3. **Open the Web Dashboard**:
   Navigate your web browser to:
   ```
   http://localhost:8080
   ```
4. **Use the Console Interface**:
   The terminal where you ran `java -cp bin railguard.Main` will display an interactive menu (Options 1–9) that can be operated simultaneously alongside the web browser!

---

## 8. Verification & Automated Test Suite

RAILGUARD comes with **two complete automated test suites**:

1. **Specification & Invariant Suite (`RailGuardTest.java`)**:
   Verifies all 17 mandatory college requirements:
   ```bash
   java -cp bin railguard.RailGuardTest
   ```
   *Expected Output: `TEST RESULTS: 17/17 PASSED (100.0%)`*

2. **HTTP Server Integration Suite (`RailGuardHttpTest.java`)**:
   Verifies all 11 static and JSON REST endpoints:
   ```bash
   java -cp bin railguard.RailGuardHttpTest
   ```
   *Expected Output: `ALL 11 HTTP SERVER INTEGRATION TESTS PASSED WITH 100% SUCCESS!`*

Or simply execute `run_tests.bat`.

---

## 9. Sample Initial Train Network

The system initializes with 10 realistic Indian Railway express trains:

| Train # | Train Name | Source | Destination | Dep | Arrv | Base Fare | Total Seats |
|---|---|---|---|---|---|---|---|
| **12011** | Kalka Shatabdi Express | Delhi | Chandigarh | 07:40 | 11:05 | ₹650.00 | 75 |
| **12012** | Kalka Shatabdi Express | Chandigarh | Delhi | 18:23 | 21:55 | ₹650.00 | 75 |
| **12004** | Lucknow Shatabdi Express | Delhi | Lucknow | 06:10 | 12:40 | ₹850.00 | 60 |
| **12003** | Lucknow Shatabdi Express | Lucknow | Delhi | 15:30 | 22:15 | ₹850.00 | 60 |
| **12056** | Jan Shatabdi Express | Chandigarh | Amritsar | 06:50 | 11:05 | ₹420.00 | 50 |
| **12055** | Jan Shatabdi Express | Amritsar | Chandigarh | 15:15 | 19:35 | ₹420.00 | 50 |
| **12414** | Pooja Superfast Express | Delhi | Jaipur | 04:30 | 09:40 | ₹510.00 | 80 |
| **12413** | Pooja Superfast Express | Jaipur | Delhi | 16:10 | 21:30 | ₹510.00 | 80 |
| **12460** | Amritsar Intercity | Amritsar | Delhi | 06:15 | 14:15 | ₹490.00 | 70 |
| **22436** | Vande Bharat Express | Delhi | Varanasi | 06:00 | 14:00 | ₹1450.00 | 45 |

---

## 10. System Invariants & Business Rules

1. **AvailableSeats $\ge$ 0**: Coach available seat count can never become negative.
2. **AvailableSeats $\le$ TotalSeats**: Coach available seats can never exceed total physical capacity.
3. **Atomic Booking**: Multi-passenger reservations confirm all passenger seats together or abort cleanly.
4. **Strict Restorations**: Cancelling a confirmed booking restores the exact seat tally back to the train coach.
5. **No Double-Cancellation**: Cancelling an already cancelled ticket rejects the operation and does not increment seats.
6. **Unique PNR**: 10-digit PNR strings are collision-checked against the reservation ledger.
7. **Audit Retention**: Cancelled bookings remain in `getAllBookings()` marked as `CANCELLED` for auditing.
8. **Consistent Fare Formula**: `Total Fare = Fare per Passenger × Number of Passengers`.

---

## 11. Limitations & Future Scope

### Limitations
- Data is stored in text files (`data/bookings.txt`) rather than an ACID database like PostgreSQL or MySQL.
- Does not implement online banking/payment gateway simulation (Razorpay, UPI).
- Berths (Lower, Upper, Middle, Side) are calculated on seat count rather than 2D coach layout graphics.

### Future Scope
- Integration with MySQL using JDBC for relational persistence.
- Addition of Waiting List (WL) and Reservation Against Cancellation (RAC) priority queues using Java `Queue` or `LinkedList`.
- PDF E-ticket export using OpenPDF or iText.
- Dynamic surge pricing based on peak holiday dates.
