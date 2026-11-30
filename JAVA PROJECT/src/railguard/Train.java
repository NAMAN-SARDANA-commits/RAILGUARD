package railguard;

/**
 * Train class representing a train running on a specific railway route.
 * Implements Bookable interface.
 * Demonstrates Core Java OOP concepts:
 * - Encapsulation (all attributes private with public getters)
 * - Interfaces (implements Bookable)
 * - Invariant Enforcement (0 <= availableSeats <= totalSeats)
 * - Constructor Overloading
 */
public class Train implements Bookable {
    // Encapsulated private attributes
    private final String trainNumber;
    private final String trainName;
    private final String source;
    private final String destination;
    private final String departureTime;
    private final String arrivalTime;
    private final double farePerPassenger;
    private final int totalSeats;
    private int availableSeats;

    /**
     * Primary Constructor - Initializes train with all seats available.
     */
    public Train(String trainNumber, String trainName, String source, String destination,
                 String departureTime, String arrivalTime, double farePerPassenger, int totalSeats) {
        this(trainNumber, trainName, source, destination, departureTime, arrivalTime, farePerPassenger, totalSeats, totalSeats);
    }

    /**
     * Overloaded Constructor - Allows setting explicit availableSeats (e.g. when reloading persisted state).
     */
    public Train(String trainNumber, String trainName, String source, String destination,
                 String departureTime, String arrivalTime, double farePerPassenger, int totalSeats, int availableSeats) {
        if (trainNumber == null || trainNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Train number cannot be null or empty.");
        }
        if (totalSeats <= 0) {
            throw new IllegalArgumentException("Total seats must be greater than zero.");
        }
        this.trainNumber = trainNumber.trim();
        this.trainName = trainName.trim();
        this.source = source.trim();
        this.destination = destination.trim();
        this.departureTime = departureTime.trim();
        this.arrivalTime = arrivalTime.trim();
        this.farePerPassenger = Math.max(0.0, farePerPassenger);
        this.totalSeats = totalSeats;
        // Invariant guard: 0 <= availableSeats <= totalSeats
        this.availableSeats = Math.max(0, Math.min(availableSeats, totalSeats));
    }

    // Getters demonstrating Encapsulation
    public String getTrainNumber() {
        return trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public String getSource() {
        return source;
    }

    public String getDestination() {
        return destination;
    }

    public String getDepartureTime() {
        return departureTime;
    }

    public String getArrivalTime() {
        return arrivalTime;
    }

    public double getFarePerPassenger() {
        return farePerPassenger;
    }

    @Override
    public int getTotalSeats() {
        return totalSeats;
    }

    @Override
    public int getAvailableSeats() {
        return availableSeats;
    }

    /**
     * Checks if requested number of seats are currently available.
     * @param count seats requested
     * @return true if seats available
     */
    public boolean hasAvailableSeats(int count) {
        return count > 0 && availableSeats >= count;
    }

    /**
     * Books a specified count of seats.
     * Thread-safe synchronized method to prevent race conditions during booking.
     * Enforces Invariant: availableSeats >= 0.
     */
    @Override
    public synchronized boolean bookSeats(int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("Seat count must be greater than zero.");
        }
        if (count > availableSeats) {
            return false; // Insufficient seats
        }
        availableSeats -= count;
        return true;
    }

    /**
     * Restores seats when a booking is cancelled.
     * Thread-safe synchronized method.
     * Enforces Invariant: availableSeats <= totalSeats.
     */
    @Override
    public synchronized boolean cancelSeats(int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("Seat count must be greater than zero.");
        }
        // Invariant: never exceed total capacity
        if (availableSeats + count > totalSeats) {
            availableSeats = totalSeats;
            return false;
        }
        availableSeats += count;
        return true;
    }

    /**
     * Prints train details in a clean tabular row.
     */
    public void displayTrainInfo() {
        System.out.printf("| %-7s | %-24s | %-12s | %-12s | %-7s | %-7s | ₹%-7.2f | %3d/%-3d |%n",
                trainNumber, trainName, source, destination, departureTime, arrivalTime,
                farePerPassenger, availableSeats, totalSeats);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s -> %s, ₹%.2f, Seats: %d/%d)",
                trainNumber, trainName, source, destination, farePerPassenger, availableSeats, totalSeats);
    }
}
