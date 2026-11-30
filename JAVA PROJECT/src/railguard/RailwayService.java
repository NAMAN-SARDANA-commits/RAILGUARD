package railguard;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Core Service class managing the Railway business logic.
 * Demonstrates Core Java OOP concepts:
 * - Encapsulation (trains and bookings managed internally)
 * - Method Overloading (calculateFare)
 * - Invariant Enforcement (accurate seat counts, overbooking prevention)
 * - Exception Handling
 * - ArrayList collections
 */
public class RailwayService {
    // Encapsulated lists of trains and bookings
    private final ArrayList<Train> trains;
    private final ArrayList<Booking> bookings;
    private final Random random;

    /**
     * Constructor initializes sample train data and loads any existing bookings.
     */
    public RailwayService() {
        this.trains = new ArrayList<>();
        this.bookings = new ArrayList<>();
        this.random = new Random();

        // 1. Initialize realistic Indian railway-style train network
        initializeTrainData();

        // 2. Load persisted bookings from file (if any exist) and reconcile seats
        ArrayList<Booking> savedBookings = SimpleFileStorage.loadBookings(this.trains);
        if (savedBookings != null && !savedBookings.isEmpty()) {
            this.bookings.addAll(savedBookings);
            System.out.println("[RailGuard] Restored " + savedBookings.size() + " bookings from local storage.");
        }
    }

    /**
     * Initializes at least 8 realistic Indian railway trains across multiple routes.
     * Note: This is sample simulated data for academic demonstration.
     */
    private void initializeTrainData() {
        // Route 1: Delhi -> Chandigarh & Chandigarh -> Delhi
        trains.add(new Train("12011", "Kalka Shatabdi Express", "Delhi", "Chandigarh", "07:40", "11:05", 650.0, 75));
        trains.add(new Train("12012", "Kalka Shatabdi Express", "Chandigarh", "Delhi", "18:23", "21:55", 650.0, 75));

        // Route 2: Delhi -> Lucknow & Lucknow -> Delhi
        trains.add(new Train("12004", "Lucknow Shatabdi Express", "Delhi", "Lucknow", "06:10", "12:40", 850.0, 60));
        trains.add(new Train("12003", "Lucknow Shatabdi Express", "Lucknow", "Delhi", "15:30", "22:15", 850.0, 60));

        // Route 3: Chandigarh -> Amritsar & Amritsar -> Chandigarh
        trains.add(new Train("12056", "Jan Shatabdi Express", "Chandigarh", "Amritsar", "06:50", "11:05", 420.0, 50));
        trains.add(new Train("12055", "Jan Shatabdi Express", "Amritsar", "Chandigarh", "15:15", "19:35", 420.0, 50));

        // Route 4: Delhi -> Jaipur & Jaipur -> Delhi
        trains.add(new Train("12414", "Pooja Superfast Express", "Delhi", "Jaipur", "04:30", "09:40", 510.0, 80));
        trains.add(new Train("12413", "Pooja Superfast Express", "Jaipur", "Delhi", "16:10", "21:30", 510.0, 80));

        // Route 5: Amritsar -> Delhi
        trains.add(new Train("12460", "Amritsar Intercity", "Amritsar", "Delhi", "06:15", "14:15", 490.0, 70));

        // Route 6: Delhi -> Varanasi Premium
        trains.add(new Train("22436", "Vande Bharat Express", "Delhi", "Varanasi", "06:00", "14:00", 1450.0, 45));
    }

    /**
     * Returns an unmodifiable-like copy of all trains.
     */
    public ArrayList<Train> getAllTrains() {
        return new ArrayList<>(trains);
    }

    /**
     * Displays all trains in standard output in a clean table format.
     */
    public void displayAllTrains() {
        System.out.println("==========================================================================================================");
        System.out.printf("| %-7s | %-24s | %-12s | %-12s | %-7s | %-7s | %-8s | %-7s |%n",
                "TRAIN#", "TRAIN NAME", "SOURCE", "DESTINATION", "DEP", "ARR", "FARE", "SEATS");
        System.out.println("==========================================================================================================");
        for (Train train : trains) {
            train.displayTrainInfo();
        }
        System.out.println("==========================================================================================================");
    }

    /**
     * Searches trains between a source and destination.
     * Case-insensitive, trims inputs, supports partial matches.
     */
    public ArrayList<Train> searchTrains(String source, String destination) {
        ArrayList<Train> results = new ArrayList<>();
        String src = (source != null) ? source.trim().toLowerCase() : "";
        String dest = (destination != null) ? destination.trim().toLowerCase() : "";

        for (Train train : trains) {
            boolean matchSrc = src.isEmpty() || train.getSource().toLowerCase().contains(src);
            boolean matchDest = dest.isEmpty() || train.getDestination().toLowerCase().contains(dest);

            if (matchSrc && matchDest) {
                results.add(train);
            }
        }
        return results;
    }

    /**
     * Finds a train by its unique train number.
     * @param trainNumber train number to lookup
     * @return Train object or null if not found
     */
    public Train findTrainByNumber(String trainNumber) {
        if (trainNumber == null) return null;
        String target = trainNumber.trim();
        for (Train t : trains) {
            if (t.getTrainNumber().equalsIgnoreCase(target)) {
                return t;
            }
        }
        return null;
    }

    /**
     * Method Overloading 1: Calculates fare given fare per passenger and count.
     */
    public double calculateFare(double farePerPassenger, int numberOfPassengers) {
        if (farePerPassenger < 0 || numberOfPassengers <= 0) {
            return 0.0;
        }
        return farePerPassenger * numberOfPassengers;
    }

    /**
     * Method Overloading 2: Calculates fare using a Train object and passenger count.
     */
    public double calculateFare(Train train, int numberOfPassengers) {
        if (train == null) {
            throw new IllegalArgumentException("Train cannot be null.");
        }
        return calculateFare(train.getFarePerPassenger(), numberOfPassengers);
    }

    /**
     * Generates a unique 10-digit Indian Railway style PNR number.
     * Guaranteed unique across all existing bookings.
     */
    public synchronized String generatePNR() {
        String pnr;
        do {
            // 2-digit railway zone prefix (e.g. 68) + 8 pseudo-random digits
            int prefix = 60 + random.nextInt(30); // 60 to 89
            long suffix = 10000000L + (long) (random.nextDouble() * 90000000L);
            pnr = String.valueOf(prefix) + String.valueOf(suffix);
        } while (isDuplicatePNR(pnr));
        return pnr;
    }

    /**
     * Checks if a PNR already exists in the system.
     */
    private boolean isDuplicatePNR(String pnr) {
        for (Booking b : bookings) {
            if (b.getPnrNumber().equalsIgnoreCase(pnr)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Books a ticket for multiple passengers under a single PNR.
     * Validates:
     * - Train exists
     * - Passenger list is valid and non-empty
     * - Each passenger details (name not blank, age 1-120, gender present)
     * - Seat availability (all passengers confirmed together, no partial bookings)
     * Decreases available seats and persists booking.
     */
    public synchronized Booking bookTicket(String trainNumber, ArrayList<Passenger> passengers) {
        Train train = findTrainByNumber(trainNumber);
        if (train == null) {
            throw new IllegalArgumentException("Train number " + trainNumber + " not found.");
        }

        if (passengers == null || passengers.isEmpty()) {
            throw new IllegalArgumentException("At least one passenger must be provided.");
        }

        // Validate each passenger
        for (int i = 0; i < passengers.size(); i++) {
            Passenger p = passengers.get(i);
            try {
                p.validate();
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Passenger #" + (i + 1) + " error: " + e.getMessage());
            }
        }

        int requestedSeats = passengers.size();

        // Strict seat availability invariant check
        if (!train.hasAvailableSeats(requestedSeats)) {
            throw new IllegalStateException("Insufficient seats available! Requested: " + requestedSeats +
                    ", Available: " + train.getAvailableSeats() + ".");
        }

        // Decrement train seats atomically
        boolean booked = train.bookSeats(requestedSeats);
        if (!booked) {
            throw new IllegalStateException("Failed to reserve seats on train " + train.getTrainNumber());
        }

        // Calculate total fare
        double totalFare = calculateFare(train, requestedSeats);

        // Generate unique PNR
        String pnr = generatePNR();

        // Format current timestamp
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        String bookingDate = sdf.format(new Date());

        // Create booking
        Booking booking = new Booking(pnr, train, passengers, totalFare, bookingDate);
        bookings.add(booking);

        // Persist to file
        SimpleFileStorage.saveBookings(bookings);

        return booking;
    }

    /**
     * Searches for a booking by PNR (case-insensitive).
     */
    public Booking searchBookingByPNR(String pnr) {
        if (pnr == null || pnr.trim().isEmpty()) {
            return null;
        }
        String target = pnr.trim();
        for (Booking b : bookings) {
            if (b.getPnrNumber().equalsIgnoreCase(target)) {
                return b;
            }
        }
        return null;
    }

    /**
     * Cancels an existing booking by PNR.
     * Enforces invariants:
     * - PNR must exist.
     * - Booking must not already be cancelled.
     * - Seats are restored to the train exactly once.
     * - Never restores more seats than total seats.
     */
    public synchronized boolean cancelTicket(String pnr) {
        Booking booking = searchBookingByPNR(pnr);
        if (booking == null) {
            throw new IllegalArgumentException("No booking found for PNR: " + pnr);
        }

        if (booking.isCancelled()) {
            throw new IllegalStateException("Booking with PNR " + pnr + " is already CANCELLED.");
        }

        // Mark booking as cancelled
        boolean success = booking.cancel();
        if (success) {
            // Restore seats to the train
            Train train = booking.getTrain();
            train.cancelSeats(booking.getNumberOfSeats());

            // Save updated state to file
            SimpleFileStorage.saveBookings(bookings);
            return true;
        }

        return false;
    }

    /**
     * Displays booking details in console by PNR.
     */
    public void displayBookingDetails(String pnr) {
        Booking booking = searchBookingByPNR(pnr);
        if (booking == null) {
            System.out.println("[Error] No reservation found with PNR: " + pnr);
            return;
        }
        booking.displayTicketDetails();
    }

    /**
     * Returns all bookings.
     */
    public ArrayList<Booking> getAllBookings() {
        return new ArrayList<>(bookings);
    }

    /**
     * Displays all bookings in a summary table on the console.
     */
    public void displayAllBookings() {
        if (bookings.isEmpty()) {
            System.out.println("No bookings recorded in the system yet.");
            return;
        }
        System.out.println("==========================================================================================================");
        System.out.printf("| %-12s | %-7s | %-22s | %-5s | %-10s | %-11s | %-16s |%n",
                "PNR NUMBER", "TRAIN#", "TRAIN NAME", "SEATS", "FARE (₹)", "STATUS", "BOOKING DATE");
        System.out.println("==========================================================================================================");
        for (Booking b : bookings) {
            System.out.printf("| %-12s | %-7s | %-22s | %-5d | %-10.2f | %-11s | %-16s |%n",
                    b.getPnrNumber(), b.getTrain().getTrainNumber(), b.getTrain().getTrainName(),
                    b.getNumberOfSeats(), b.getTotalFare(), b.getBookingStatus(), b.getBookingDate());
        }
        System.out.println("==========================================================================================================");
    }

    /**
     * Calculates high-level summary statistics for the dashboard overview.
     */
    public Map<String, Object> getDashboardStats() {
        int totalTrains = trains.size();
        int totalSeats = 0;
        int availableSeats = 0;
        for (Train t : trains) {
            totalSeats += t.getTotalSeats();
            availableSeats += t.getAvailableSeats();
        }

        int totalBookings = bookings.size();
        int confirmedBookings = 0;
        int cancelledBookings = 0;

        for (Booking b : bookings) {
            if (b.isConfirmed()) {
                confirmedBookings++;
            } else if (b.isCancelled()) {
                cancelledBookings++;
            }
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalTrains", totalTrains);
        stats.put("totalSeats", totalSeats);
        stats.put("availableSeats", availableSeats);
        stats.put("bookedSeats", totalSeats - availableSeats);
        stats.put("totalBookings", totalBookings);
        stats.put("confirmedBookings", confirmedBookings);
        stats.put("cancelledBookings", cancelledBookings);
        return stats;
    }
}
