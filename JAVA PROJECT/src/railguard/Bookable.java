package railguard;

/**
 * Interface representing any reserveable entity that manages seat inventory.
 * Demonstrates the Core Java OOP concept of Interfaces and Abstraction.
 */
public interface Bookable {
    /**
     * Attempts to book a given number of seats.
     * @param count Number of seats to book (must be > 0 and <= availableSeats)
     * @return true if booking succeeded, false otherwise
     */
    boolean bookSeats(int count);

    /**
     * Restores seats upon cancellation.
     * @param count Number of seats to restore
     * @return true if restored without exceeding total capacity, false otherwise
     */
    boolean cancelSeats(int count);

    /**
     * Returns the currently available seat count.
     */
    int getAvailableSeats();

    /**
     * Returns the total capacity of seats.
     */
    int getTotalSeats();
}
