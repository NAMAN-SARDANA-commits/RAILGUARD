package railguard;

import java.util.ArrayList;

/**
 * Booking class representing a reservation made under a unique 10-digit PNR.
 * Demonstrates Core Java OOP concepts:
 * - Composition (contains a Train object and an ArrayList of Passenger objects)
 * - Encapsulation (private fields, state mutator with invariant checking)
 * - Static final constants
 * - ArrayList collection usage
 */
public class Booking {
    // Static final constants for booking statuses
    public static final String STATUS_CONFIRMED = "CONFIRMED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    // Encapsulated attributes
    private final String pnrNumber;
    private final Train train;
    private final ArrayList<Passenger> passengers;
    private final int numberOfSeats;
    private final double totalFare;
    private String bookingStatus; // CONFIRMED or CANCELLED
    private final String bookingDate;

    /**
     * Primary Constructor for a newly booked ticket (defaults to CONFIRMED).
     */
    public Booking(String pnrNumber, Train train, ArrayList<Passenger> passengers, double totalFare, String bookingDate) {
        this(pnrNumber, train, passengers, totalFare, STATUS_CONFIRMED, bookingDate);
    }

    /**
     * Overloaded Constructor (used when restoring saved bookings with specific status).
     */
    public Booking(String pnrNumber, Train train, ArrayList<Passenger> passengers, double totalFare,
                   String bookingStatus, String bookingDate) {
        if (pnrNumber == null || pnrNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("PNR number cannot be null or empty.");
        }
        if (train == null) {
            throw new IllegalArgumentException("Train cannot be null.");
        }
        if (passengers == null || passengers.isEmpty()) {
            throw new IllegalArgumentException("Passenger list cannot be null or empty.");
        }
        this.pnrNumber = pnrNumber.trim();
        this.train = train;
        this.passengers = new ArrayList<>(passengers); // Defensive copy
        this.numberOfSeats = passengers.size();
        this.totalFare = totalFare;
        this.bookingStatus = bookingStatus != null ? bookingStatus.trim().toUpperCase() : STATUS_CONFIRMED;
        this.bookingDate = (bookingDate != null && !bookingDate.trim().isEmpty()) ? bookingDate.trim() : "N/A";
    }

    public String getPnrNumber() {
        return pnrNumber;
    }

    public Train getTrain() {
        return train;
    }

    public ArrayList<Passenger> getPassengers() {
        return new ArrayList<>(passengers); // Return copy to protect internal state
    }

    public int getNumberOfSeats() {
        return numberOfSeats;
    }

    public double getTotalFare() {
        return totalFare;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }

    public String getBookingDate() {
        return bookingDate;
    }

    public boolean isConfirmed() {
        return STATUS_CONFIRMED.equalsIgnoreCase(bookingStatus);
    }

    public boolean isCancelled() {
        return STATUS_CANCELLED.equalsIgnoreCase(bookingStatus);
    }

    /**
     * Cancels the booking if it is currently CONFIRMED.
     * Prevents repeated cancellation.
     * @return true if status was successfully changed to CANCELLED; false if already cancelled.
     */
    public synchronized boolean cancel() {
        if (isCancelled()) {
            return false; // Already cancelled
        }
        this.bookingStatus = STATUS_CANCELLED;
        return true;
    }

    /**
     * Formats and prints comprehensive ticket details to standard output.
     */
    public void displayTicketDetails() {
        System.out.println("==================================================================");
        System.out.println("            RAILGUARD - OFFICIAL PASSENGER E-TICKET              ");
        System.out.println("==================================================================");
        System.out.printf(" PNR NUMBER      : %-20s STATUS       : [%s]%n", pnrNumber, bookingStatus);
        System.out.printf(" BOOKING DATE    : %-20s SEATS BOOKED : %d%n", bookingDate, numberOfSeats);
        System.out.println("------------------------------------------------------------------");
        System.out.printf(" TRAIN           : %s - %s%n", train.getTrainNumber(), train.getTrainName());
        System.out.printf(" JOURNEY         : %s -> %s%n", train.getSource(), train.getDestination());
        System.out.printf(" DEPARTURE       : %-15s ARRIVAL      : %s%n", train.getDepartureTime(), train.getArrivalTime());
        System.out.printf(" BASE FARE/PSGR  : ₹%.2f             TOTAL FARE   : ₹%.2f%n",
                train.getFarePerPassenger(), totalFare);
        System.out.println("------------------------------------------------------------------");
        System.out.println(" PASSENGER DETAILS:");
        for (int i = 0; i < passengers.size(); i++) {
            Passenger p = passengers.get(i);
            System.out.printf("   %d. Name: %-22s | Age: %-3d | Gender: %s%n",
                    (i + 1), p.getName(), p.getAge(), p.getGender());
        }
        System.out.println("==================================================================");
    }

    @Override
    public String toString() {
        return String.format("PNR: %s | Train: %s (%s->%s) | Seats: %d | Fare: ₹%.2f | Status: %s",
                pnrNumber, train.getTrainNumber(), train.getSource(), train.getDestination(),
                numberOfSeats, totalFare, bookingStatus);
    }
}
