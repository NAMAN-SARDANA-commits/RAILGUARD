package railguard;

import java.io.File;
import java.util.ArrayList;

/**
 * Automated Verification & Invariant Test Suite for RAILGUARD.
 * Verifies all 17 system scenarios and core OOP invariants.
 */
public class RailGuardTest {
    private static int testsPassed = 0;
    private static int testsTotal = 0;

    public static void main(String[] args) {
        System.out.println("==================================================================");
        System.out.println("         RAILGUARD - AUTOMATED VERIFICATION TEST SUITE           ");
        System.out.println("==================================================================");

        // Clean any old test data file to start fresh
        File testFile = new File("data/bookings.txt");
        if (testFile.exists()) {
            testFile.delete();
        }

        RailwayService service = new RailwayService();

        // 1. Display all trains
        runTest("1. Display all trains", () -> {
            ArrayList<Train> all = service.getAllTrains();
            assertCondition(all != null && all.size() >= 8, "Expected at least 8 trains, found " + (all != null ? all.size() : 0));
        });

        // 2. Search for a valid route
        runTest("2. Search for a valid route (Delhi -> Chandigarh)", () -> {
            ArrayList<Train> results = service.searchTrains("Delhi", "Chandigarh");
            assertCondition(!results.isEmpty(), "Expected at least 1 train for Delhi -> Chandigarh");
            assertCondition(results.get(0).getSource().equalsIgnoreCase("Delhi"), "Source should match Delhi");
        });

        // 3. Search for a nonexistent route
        runTest("3. Search for a nonexistent route (Kashmir -> Kanyakumari)", () -> {
            ArrayList<Train> results = service.searchTrains("Kashmir", "Kanyakumari");
            assertCondition(results.isEmpty(), "Expected 0 trains for nonexistent route");
        });

        // 4. Book one passenger
        final String[] pnr1Holder = new String[1];
        runTest("4. Book one passenger", () -> {
            Train t = service.findTrainByNumber("12011");
            int initialSeats = t.getAvailableSeats();

            ArrayList<Passenger> pList = new ArrayList<>();
            pList.add(new Passenger("Aarav Mehta", 29, "Male"));

            Booking b = service.bookTicket("12011", pList);
            pnr1Holder[0] = b.getPnrNumber();

            assertCondition(b != null, "Booking should not be null");
            assertCondition(b.getNumberOfSeats() == 1, "Seats booked should be 1");
            assertCondition(b.getTotalFare() == t.getFarePerPassenger(), "Fare should match single passenger fare");
            assertCondition(t.getAvailableSeats() == initialSeats - 1, "Available seats must decrease by 1");
            assertCondition(b.isConfirmed(), "Status should be CONFIRMED");
        });

        // 5. Book multiple passengers under a single PNR
        final String[] pnr2Holder = new String[1];
        runTest("5. Book multiple passengers under a single PNR", () -> {
            Train t = service.findTrainByNumber("12004");
            int initialSeats = t.getAvailableSeats();

            ArrayList<Passenger> pList = new ArrayList<>();
            pList.add(new Passenger("Rahul Sharma", 32, "Male"));
            pList.add(new Passenger("Priya Sharma", 29, "Female"));
            pList.add(new Passenger("Aman Sharma", 8, "Male"));

            Booking b = service.bookTicket("12004", pList);
            pnr2Holder[0] = b.getPnrNumber();

            assertCondition(b.getNumberOfSeats() == 3, "Seats booked should be 3");
            assertCondition(b.getPassengers().size() == 3, "Passenger count should be 3");
            assertCondition(b.getTotalFare() == 3 * t.getFarePerPassenger(), "Total fare must be 3 * farePerPassenger");
            assertCondition(t.getAvailableSeats() == initialSeats - 3, "Available seats must decrease by 3");
        });

        // 6. Book exactly all remaining seats
        runTest("6. Book exactly all remaining seats", () -> {
            Train t = service.findTrainByNumber("22436"); // Vande Bharat has 45 seats
            int remaining = t.getAvailableSeats();

            ArrayList<Passenger> pList = new ArrayList<>();
            for (int i = 0; i < remaining; i++) {
                pList.add(new Passenger("Passenger" + i, 25, "Other"));
            }

            Booking b = service.bookTicket("22436", pList);
            assertCondition(b != null, "Booking must succeed");
            assertCondition(t.getAvailableSeats() == 0, "Available seats must be exactly 0 after booking all seats");
        });

        // 7. Attempt to overbook (Invariant test: AvailableSeats >= 0)
        runTest("7. Attempt to overbook (AvailableSeats >= 0)", () -> {
            Train t = service.findTrainByNumber("22436");
            assertCondition(t.getAvailableSeats() == 0, "Train should have 0 seats left");

            ArrayList<Passenger> pList = new ArrayList<>();
            pList.add(new Passenger("Overbook Test", 30, "Male"));

            boolean caught = false;
            try {
                service.bookTicket("22436", pList);
            } catch (IllegalStateException e) {
                caught = true;
            }
            assertCondition(caught, "System must reject overbooking when available seats = 0");
            assertCondition(t.getAvailableSeats() == 0, "Available seats must remain 0 and not become negative");
        });

        // 8. Enter invalid passenger age (< 1 or > 120)
        runTest("8. Enter invalid passenger age (Negative or > 120)", () -> {
            ArrayList<Passenger> pList = new ArrayList<>();
            pList.add(new Passenger("Invalid Age Person", -5, "Male"));

            boolean caught = false;
            try {
                service.bookTicket("12011", pList);
            } catch (IllegalArgumentException e) {
                caught = true;
            }
            assertCondition(caught, "System must reject negative age");

            pList.clear();
            pList.add(new Passenger("Super Old Person", 150, "Male"));
            caught = false;
            try {
                service.bookTicket("12011", pList);
            } catch (IllegalArgumentException e) {
                caught = true;
            }
            assertCondition(caught, "System must reject age > 120");
        });

        // 9. Enter invalid passenger count (empty list)
        runTest("9. Enter invalid passenger count (Empty list)", () -> {
            boolean caught = false;
            try {
                service.bookTicket("12011", new ArrayList<>());
            } catch (IllegalArgumentException e) {
                caught = true;
            }
            assertCondition(caught, "System must reject empty passenger list");
        });

        // 10. View booking using a valid PNR
        runTest("10. View booking using a valid PNR", () -> {
            Booking b = service.searchBookingByPNR(pnr1Holder[0]);
            assertCondition(b != null, "Booking must be found for valid PNR");
            assertCondition(b.getPnrNumber().equals(pnr1Holder[0]), "PNR must match");
        });

        // 11. View booking using an invalid PNR
        runTest("11. View booking using an invalid PNR", () -> {
            Booking b = service.searchBookingByPNR("0000000000");
            assertCondition(b == null, "Invalid PNR must return null");
        });

        // 12. Cancel a valid booking
        runTest("12. Cancel a valid booking", () -> {
            Train t = service.findTrainByNumber("12011");
            int seatsBeforeCancel = t.getAvailableSeats();

            boolean cancelled = service.cancelTicket(pnr1Holder[0]);
            assertCondition(cancelled, "Cancellation should return true");

            Booking b = service.searchBookingByPNR(pnr1Holder[0]);
            assertCondition(b.isCancelled(), "Status must be CANCELLED");
            assertCondition(t.getAvailableSeats() == seatsBeforeCancel + 1, "Seats must increase by 1 after cancellation");
        });

        // 13. Cancel an already cancelled booking
        runTest("13. Cancel an already cancelled booking", () -> {
            boolean caught = false;
            try {
                service.cancelTicket(pnr1Holder[0]);
            } catch (IllegalStateException e) {
                caught = true;
            }
            assertCondition(caught, "Attempting to cancel an already cancelled ticket must be rejected");
        });

        // 14. Verify seats are restored after cancellation
        runTest("14. Verify seats are restored after multi-passenger cancellation", () -> {
            Train t = service.findTrainByNumber("12004");
            int seatsBefore = t.getAvailableSeats();

            service.cancelTicket(pnr2Holder[0]);
            int seatsAfter = t.getAvailableSeats();

            assertCondition(seatsAfter == seatsBefore + 3, "All 3 seats must be restored to train");
        });

        // 15. Verify seats are not restored twice (Invariant test)
        runTest("15. Verify seats are not restored twice", () -> {
            Train t = service.findTrainByNumber("12004");
            int seatsCurrent = t.getAvailableSeats();

            try {
                service.cancelTicket(pnr2Holder[0]);
            } catch (Exception ignored) {}

            assertCondition(t.getAvailableSeats() == seatsCurrent, "Seats must NOT change on repeated cancellation attempt");
        });

        // 16. Verify booking history contains cancelled bookings
        runTest("16. Verify booking history contains cancelled bookings", () -> {
            ArrayList<Booking> history = service.getAllBookings();
            boolean foundCancelled = false;
            for (Booking b : history) {
                if (b.getPnrNumber().equals(pnr1Holder[0]) && b.isCancelled()) {
                    foundCancelled = true;
                    break;
                }
            }
            assertCondition(foundCancelled, "Cancelled booking must remain in booking history");
        });

        // 17. Verify PNR uniqueness
        runTest("17. Verify PNR uniqueness", () -> {
            ArrayList<String> pnrs = new ArrayList<>();
            for (int i = 0; i < 50; i++) {
                String pnr = service.generatePNR();
                assertCondition(!pnrs.contains(pnr), "Duplicate PNR detected: " + pnr);
                assertCondition(pnr.length() == 10, "PNR length must be 10 digits");
                pnrs.add(pnr);
            }
        });

        System.out.println("==================================================================");
        System.out.printf("TEST RESULTS: %d/%d PASSED (%.1f%%)%n",
                testsPassed, testsTotal, (100.0 * testsPassed / testsTotal));
        System.out.println("==================================================================");

        if (testsPassed == testsTotal) {
            System.out.println("ALL SYSTEM INVARIANTS AND SPECIFICATIONS SATISFIED!");
        } else {
            System.err.println("SOME TESTS FAILED! Review test outputs above.");
            System.exit(1);
        }
    }

    private static void runTest(String testName, Runnable testCode) {
        testsTotal++;
        try {
            testCode.run();
            System.out.println(" [PASS] " + testName);
            testsPassed++;
        } catch (Throwable t) {
            System.err.println(" [FAIL] " + testName + " -> " + t.getMessage());
        }
    }

    private static void assertCondition(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
