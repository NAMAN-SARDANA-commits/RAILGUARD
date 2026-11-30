package railguard;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;

/**
 * Utility class providing simple, transparent file persistence for RailGuard bookings.
 * Demonstrates Core Java File I/O concepts:
 * - File, FileReader, BufferedReader
 * - FileWriter, BufferedWriter
 * - String splitting, delimiter-based serialization
 * - Robust Exception Handling (try-with-resources)
 */
public class SimpleFileStorage {
    private static final String DATA_DIR = "data";
    private static final String FILE_NAME = "data/bookings.txt";
    private static final String FIELD_DELIMITER = "\\|";
    private static final String PASSENGER_DELIMITER = ";";
    private static final String DETAIL_DELIMITER = ":";

    /**
     * Saves all current bookings to the data/bookings.txt file.
     * Line format:
     * PNR|trainNumber|status|totalFare|bookingDate|Name:Age:Gender;Name:Age:Gender
     */
    public static synchronized void saveBookings(ArrayList<Booking> bookings) {
        File dir = new File(DATA_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(FILE_NAME, false))) {
            for (Booking booking : bookings) {
                StringBuilder line = new StringBuilder();
                line.append(booking.getPnrNumber()).append("|")
                    .append(booking.getTrain().getTrainNumber()).append("|")
                    .append(booking.getBookingStatus()).append("|")
                    .append(booking.getTotalFare()).append("|")
                    .append(booking.getBookingDate()).append("|");

                ArrayList<Passenger> passengers = booking.getPassengers();
                for (int i = 0; i < passengers.size(); i++) {
                    Passenger p = passengers.get(i);
                    line.append(p.getName()).append(":")
                        .append(p.getAge()).append(":")
                        .append(p.getGender());
                    if (i < passengers.size() - 1) {
                        line.append(";");
                    }
                }
                writer.write(line.toString());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("[FileStorage] Warning: Failed to save bookings to file: " + e.getMessage());
        }
    }

    /**
     * Loads saved bookings from data/bookings.txt and updates train seat availability accordingly.
     * @param trains The loaded list of trains to link against
     * @return List of reconstructed Booking objects
     */
    public static synchronized ArrayList<Booking> loadBookings(ArrayList<Train> trains) {
        ArrayList<Booking> loadedBookings = new ArrayList<>();
        File file = new File(FILE_NAME);
        if (!file.exists()) {
            return loadedBookings; // No saved file yet
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue; // Skip comments and empty lines
                }

                try {
                    String[] parts = line.split(FIELD_DELIMITER, 6);
                    if (parts.length < 6) {
                        continue; // Malformed record, skip safely
                    }

                    String pnr = parts[0].trim();
                    String trainNo = parts[1].trim();
                    String status = parts[2].trim();
                    double totalFare = Double.parseDouble(parts[3].trim());
                    String date = parts[4].trim();
                    String psgrData = parts[5].trim();

                    // Find corresponding train
                    Train matchedTrain = null;
                    for (Train t : trains) {
                        if (t.getTrainNumber().equalsIgnoreCase(trainNo)) {
                            matchedTrain = t;
                            break;
                        }
                    }

                    if (matchedTrain == null) {
                        System.err.println("[FileStorage] Skipped booking " + pnr + ": Train " + trainNo + " not found.");
                        continue;
                    }

                    // Parse passenger list
                    ArrayList<Passenger> passengers = new ArrayList<>();
                    String[] psgrEntries = psgrData.split(PASSENGER_DELIMITER);
                    for (String entry : psgrEntries) {
                        String[] pDetails = entry.split(DETAIL_DELIMITER);
                        if (pDetails.length >= 3) {
                            String pName = pDetails[0].trim();
                            int pAge = Integer.parseInt(pDetails[1].trim());
                            String pGender = pDetails[2].trim();
                            passengers.add(new Passenger(pName, pAge, pGender));
                        }
                    }

                    if (passengers.isEmpty()) {
                        continue;
                    }

                    // Reconstruct booking object
                    Booking booking = new Booking(pnr, matchedTrain, passengers, totalFare, status, date);

                    // If booking was CONFIRMED, deduct seats from the train's available count
                    if (booking.isConfirmed()) {
                        matchedTrain.bookSeats(passengers.size());
                    }

                    loadedBookings.add(booking);
                } catch (Exception parseEx) {
                    System.err.println("[FileStorage] Warning: Skipping corrupted record: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("[FileStorage] Notice: Error reading bookings file: " + e.getMessage());
        }

        return loadedBookings;
    }
}
