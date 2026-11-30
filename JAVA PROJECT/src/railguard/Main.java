package railguard;

import java.awt.Desktop;
import java.net.URI;
import java.util.ArrayList;
import java.util.Map;
import java.util.Scanner;

/**
 * Main Application Entry Point for RAILGUARD.
 * Responsibilities:
 * - Initializes the core RailwayService
 * - Launches the lightweight built-in HTTP Web Server on port 8080
 * - Provides an interactive Core Java Console CLI for viva examination & demonstrations
 * - Coordinates end-to-end user workflows
 */
public class Main {
    private static final int DEFAULT_SERVER_PORT = 8080;

    public static void main(String[] args) {
        printBanner();

        // 1. Initialize Core Railway Business Service
        RailwayService service = new RailwayService();

        // 2. Launch Built-in Web Server (No external libraries!)
        RailGuardServer webServer = new RailGuardServer(service, DEFAULT_SERVER_PORT);
        try {
            webServer.start();
        } catch (Exception e) {
            System.err.println("[Main] Warning: Could not start web server: " + e.getMessage());
            System.err.println("[Main] Continuing in Console-Only mode.");
        }

        // 3. Attempt to auto-open browser if supported
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                // Desktop.getDesktop().browse(new URI("http://localhost:8080"));
            }
        } catch (Exception ignored) {}

        // 4. Interactive Console CLI Loop (or Background Daemon mode if no interactive console)
        boolean isServerOnly = args.length > 0 && ("--server".equalsIgnoreCase(args[0]) || "-s".equalsIgnoreCase(args[0]));
        
        if (isServerOnly || (System.console() == null && !new Scanner(System.in).hasNextLine())) {
            System.out.println("[Main] Running in background server mode.");
            System.out.println("[Main] Web Dashboard accessible at: http://localhost:8080");
            try {
                // Keep server thread alive
                Thread.currentThread().join();
            } catch (InterruptedException e) {
                System.out.println("[Main] Server interrupted, shutting down.");
            }
        } else {
            runConsoleInterface(service);
        }

        // Cleanup on exit
        webServer.stop();
        System.out.println("\nThank you for using RAILGUARD. Goodbye!");
    }

    private static void printBanner() {
        System.out.println("==========================================================================================");
        System.out.println("   ____       _ _  ____                     _ ");
        System.out.println("  |  _ \\ __ _(_) |/ ___|_   _  __ _ _ __ __| |");
        System.out.println("  | |_) / _` | | | |  _| | | |/ _` | '__/ _` |");
        System.out.println("  |  _ < (_| | | | |_| | |_| | (_| | | | (_| |");
        System.out.println("  |_| \\_\\__,_|_|_|\\____|\\__,_|\\__,_|_|  \\__,_|");
        System.out.println("      RAILWAY RESERVATION & SEAT MANAGEMENT SYSTEM");
        System.out.println("==========================================================================================");
        System.out.println(" [College Academic Project - Core Java & Object Oriented Programming]");
        System.out.println(" Web Dashboard URL : http://localhost:8080");
        System.out.println("==========================================================================================");
    }

    private static void runConsoleInterface(RailwayService service) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            printMenu();
            System.out.print("Enter your choice (1-9): ");
            String input = scanner.hasNextLine() ? scanner.nextLine().trim() : "9";

            switch (input) {
                case "1":
                    handleDisplayAllTrains(service);
                    break;
                case "2":
                    handleSearchTrains(service, scanner);
                    break;
                case "3":
                    handleBookTicket(service, scanner);
                    break;
                case "4":
                    handleSearchPNR(service, scanner);
                    break;
                case "5":
                    handleCancelTicket(service, scanner);
                    break;
                case "6":
                    handleViewAllBookings(service);
                    break;
                case "7":
                    handleDashboardStats(service);
                    break;
                case "8":
                    handleOpenBrowser();
                    break;
                case "9":
                    running = false;
                    break;
                default:
                    System.out.println("\n[Error] Invalid choice! Please select an option between 1 and 9.\n");
                    break;
            }

            if (running) {
                System.out.print("\nPress ENTER to continue...");
                if (scanner.hasNextLine()) {
                    scanner.nextLine();
                }
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n------------------------------------------------------------------------------------------");
        System.out.println("                                  MAIN CONSOLE MENU");
        System.out.println("------------------------------------------------------------------------------------------");
        System.out.println(" 1. View All Available Trains");
        System.out.println(" 2. Search Trains by Route (Source -> Destination)");
        System.out.println(" 3. Book Railway Ticket (Multi-Passenger)");
        System.out.println(" 4. View Booking Details by PNR");
        System.out.println(" 5. Cancel Ticket by PNR");
        System.out.println(" 6. View All Bookings (Booking History)");
        System.out.println(" 7. View System Dashboard Overview & Statistics");
        System.out.println(" 8. Open Web UI Dashboard (http://localhost:8080)");
        System.out.println(" 9. Exit Application");
        System.out.println("------------------------------------------------------------------------------------------");
    }

    private static void handleDisplayAllTrains(RailwayService service) {
        System.out.println("\n>>> ALL TRAINS SCHEDULE & SEAT AVAILABILITY <<<");
        service.displayAllTrains();
    }

    private static void handleSearchTrains(RailwayService service, Scanner scanner) {
        System.out.println("\n>>> SEARCH TRAINS BY ROUTE <<<");
        System.out.print("Enter Source Station (leave blank for any): ");
        String src = scanner.nextLine().trim();
        System.out.print("Enter Destination Station (leave blank for any): ");
        String dest = scanner.nextLine().trim();

        ArrayList<Train> results = service.searchTrains(src, dest);
        if (results.isEmpty()) {
            System.out.println("\n[Result] No trains found matching route: '" + src + "' -> '" + dest + "'");
        } else {
            System.out.println("\n[Result] Found " + results.size() + " matching train(s):");
            System.out.println("==========================================================================================================");
            System.out.printf("| %-7s | %-24s | %-12s | %-12s | %-7s | %-7s | %-8s | %-7s |%n",
                    "TRAIN#", "TRAIN NAME", "SOURCE", "DESTINATION", "DEP", "ARR", "FARE", "SEATS");
            System.out.println("==========================================================================================================");
            for (Train t : results) {
                t.displayTrainInfo();
            }
            System.out.println("==========================================================================================================");
        }
    }

    private static void handleBookTicket(RailwayService service, Scanner scanner) {
        System.out.println("\n>>> BOOK RAILWAY TICKET <<<");
        System.out.print("Enter Train Number: ");
        String trainNo = scanner.nextLine().trim();

        Train train = service.findTrainByNumber(trainNo);
        if (train == null) {
            System.out.println("[Error] Train number '" + trainNo + "' does not exist!");
            return;
        }

        System.out.printf("Selected: [%s] %s (%s -> %s)%n", train.getTrainNumber(), train.getTrainName(), train.getSource(), train.getDestination());
        System.out.printf("Fare per Passenger: ₹%.2f | Available Seats: %d/%d%n",
                train.getFarePerPassenger(), train.getAvailableSeats(), train.getTotalSeats());

        if (train.getAvailableSeats() <= 0) {
            System.out.println("[Notice] Sorry, this train is SOLD OUT. No seats available.");
            return;
        }

        System.out.print("Enter number of passengers: ");
        String countStr = scanner.nextLine().trim();
        int count;
        try {
            count = Integer.parseInt(countStr);
            if (count <= 0) {
                System.out.println("[Error] Passenger count must be greater than zero.");
                return;
            }
            if (count > train.getAvailableSeats()) {
                System.out.println("[Error] Cannot book " + count + " seats! Only " + train.getAvailableSeats() + " seats are available.");
                return;
            }
        } catch (NumberFormatException e) {
            System.out.println("[Error] Invalid numeric input for passenger count.");
            return;
        }

        ArrayList<Passenger> passengers = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            System.out.println("\n--- Passenger #" + i + " Details ---");
            System.out.print("Full Name: ");
            String name = scanner.nextLine().trim();
            if (name.isEmpty()) {
                System.out.println("[Error] Passenger name cannot be blank. Booking aborted.");
                return;
            }

            System.out.print("Age: ");
            String ageStr = scanner.nextLine().trim();
            int age;
            try {
                age = Integer.parseInt(ageStr);
                if (age <= 0 || age > 120) {
                    System.out.println("[Error] Age must be between 1 and 120. Booking aborted.");
                    return;
                }
            } catch (NumberFormatException e) {
                System.out.println("[Error] Age must be a valid number. Booking aborted.");
                return;
            }

            System.out.print("Gender (Male/Female/Other): ");
            String gender = scanner.nextLine().trim();
            if (gender.isEmpty()) {
                gender = "Unspecified";
            }

            passengers.add(new Passenger(name, age, gender));
        }

        // Fare preview
        double estimatedFare = service.calculateFare(train, passengers.size());
        System.out.println("\n----------------------------------------");
        System.out.printf("Total Fare Calculation: %d passengers x ₹%.2f = ₹%.2f%n",
                passengers.size(), train.getFarePerPassenger(), estimatedFare);
        System.out.println("----------------------------------------");
        System.out.print("Confirm booking? (yes/no): ");
        String confirm = scanner.nextLine().trim().toLowerCase();

        if (confirm.startsWith("y")) {
            try {
                Booking booking = service.bookTicket(train.getTrainNumber(), passengers);
                System.out.println("\n[SUCCESS] Ticket booked successfully!");
                booking.displayTicketDetails();
            } catch (Exception e) {
                System.out.println("\n[Booking Failed] " + e.getMessage());
            }
        } else {
            System.out.println("[Notice] Booking cancelled by user.");
        }
    }

    private static void handleSearchPNR(RailwayService service, Scanner scanner) {
        System.out.println("\n>>> PNR ENQUIRY & TICKET DETAILS <<<");
        System.out.print("Enter 10-digit PNR Number: ");
        String pnr = scanner.nextLine().trim();
        service.displayBookingDetails(pnr);
    }

    private static void handleCancelTicket(RailwayService service, Scanner scanner) {
        System.out.println("\n>>> CANCEL TICKET <<<");
        System.out.print("Enter 10-digit PNR Number to Cancel: ");
        String pnr = scanner.nextLine().trim();

        Booking booking = service.searchBookingByPNR(pnr);
        if (booking == null) {
            System.out.println("[Error] No booking found with PNR: " + pnr);
            return;
        }

        System.out.println("\nBooking Details Found:");
        System.out.printf("PNR: %s | Train: %s (%s -> %s) | Status: [%s] | Seats: %d | Fare: ₹%.2f%n",
                booking.getPnrNumber(), booking.getTrain().getTrainName(),
                booking.getTrain().getSource(), booking.getTrain().getDestination(),
                booking.getBookingStatus(), booking.getNumberOfSeats(), booking.getTotalFare());

        if (booking.isCancelled()) {
            System.out.println("[Warning] This booking is ALREADY CANCELLED. No further action can be taken.");
            return;
        }

        System.out.print("\nAre you SURE you want to cancel this booking? (yes/no): ");
        String confirm = scanner.nextLine().trim().toLowerCase();

        if (confirm.startsWith("y")) {
            try {
                service.cancelTicket(pnr);
                System.out.println("\n[SUCCESS] Ticket with PNR " + pnr + " has been cancelled.");
                System.out.println("Seats (" + booking.getNumberOfSeats() + ") have been successfully restored to Train "
                        + booking.getTrain().getTrainNumber() + ".");
            } catch (Exception e) {
                System.out.println("\n[Cancellation Failed] " + e.getMessage());
            }
        } else {
            System.out.println("[Notice] Cancellation aborted.");
        }
    }

    private static void handleViewAllBookings(RailwayService service) {
        System.out.println("\n>>> ALL SYSTEM BOOKINGS (HISTORY) <<<");
        service.displayAllBookings();
    }

    private static void handleDashboardStats(RailwayService service) {
        Map<String, Object> stats = service.getDashboardStats();
        System.out.println("\n==================================================");
        System.out.println("            RAILGUARD DASHBOARD OVERVIEW          ");
        System.out.println("==================================================");
        System.out.println(" Total Operational Trains : " + stats.get("totalTrains"));
        System.out.println(" Total Fleet Capacity     : " + stats.get("totalSeats") + " seats");
        System.out.println(" Currently Available      : " + stats.get("availableSeats") + " seats");
        System.out.println(" Currently Booked Seats   : " + stats.get("bookedSeats") + " seats");
        System.out.println(" Total Bookings Recorded  : " + stats.get("totalBookings"));
        System.out.println(" Confirmed Bookings       : " + stats.get("confirmedBookings"));
        System.out.println(" Cancelled Bookings       : " + stats.get("cancelledBookings"));
        System.out.println("==================================================");
    }

    private static void handleOpenBrowser() {
        System.out.println("\nPlease open your web browser and navigate to:");
        System.out.println(">>> http://localhost:8080 <<<");
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI("http://localhost:8080"));
                System.out.println("[Notice] Browser opened automatically.");
            }
        } catch (Exception e) {
            System.out.println("[Notice] Could not auto-launch browser. Please copy and paste the URL into your browser.");
        }
    }
}
