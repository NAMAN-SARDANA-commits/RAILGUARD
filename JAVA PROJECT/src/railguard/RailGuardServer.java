package railguard;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Built-in HTTP Server powered by com.sun.net.httpserver.HttpServer (Standard Java SE).
 * Serves the modern HTML5/CSS3/JS Web UI and provides lightweight JSON REST endpoints.
 * ZERO external dependencies required!
 */
public class RailGuardServer {
    private final RailwayService service;
    private final int port;
    private HttpServer server;

    public RailGuardServer(RailwayService service, int port) {
        this.service = service;
        this.port = port;
    }

    public void start() throws IOException {
        int activePort = this.port;
        boolean started = false;

        // Try preferred port, fallback to port+1 or port+2 if busy
        while (!started && activePort <= this.port + 5) {
            try {
                server = HttpServer.create(new InetSocketAddress(activePort), 0);
                started = true;
            } catch (IOException e) {
                System.out.println("[RailGuardServer] Port " + activePort + " is in use, trying " + (activePort + 1));
                activePort++;
            }
        }

        if (!started) {
            throw new IOException("Could not bind HTTP server to any port between " + port + " and " + (port + 5));
        }

        // Contexts for Static Assets and API endpoints
        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/stats", new StatsHandler());
        server.createContext("/api/trains", new TrainsHandler());
        server.createContext("/api/book", new BookingHandler());
        server.createContext("/api/booking", new SingleBookingHandler());
        server.createContext("/api/cancel", new CancelHandler());
        server.createContext("/api/bookings", new AllBookingsHandler());

        server.setExecutor(null); // Default executor
        server.start();

        System.out.println("==================================================================");
        System.out.println(">>> RAILGUARD WEB SERVER ONLINE <<<");
        System.out.println(">>> Open in your web browser: http://localhost:" + activePort);
        System.out.println("==================================================================");
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    // -------------------------------------------------------------------------
    // HTTP Handlers
    // -------------------------------------------------------------------------

    /**
     * Serves static frontend files from the "web" folder.
     */
    private class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path == null || path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            }

            File file = new File("web" + path);
            if (!file.exists() || file.isDirectory()) {
                // If not found, fallback to index.html or 404
                file = new File("web/index.html");
                if (!file.exists()) {
                    sendResponse(exchange, 404, "text/plain", "404 Not Found");
                    return;
                }
            }

            String contentType = getMimeType(file.getName());
            byte[] fileBytes = readFileToBytes(file);
            sendResponse(exchange, 200, contentType, fileBytes);
        }
    }

    /**
     * Handler for /api/stats (Dashboard KPI Metrics)
     */
    private class StatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            Map<String, Object> stats = service.getDashboardStats();
            StringBuilder json = new StringBuilder();
            json.append("{");
            json.append("\"totalTrains\":").append(stats.get("totalTrains")).append(",");
            json.append("\"totalSeats\":").append(stats.get("totalSeats")).append(",");
            json.append("\"availableSeats\":").append(stats.get("availableSeats")).append(",");
            json.append("\"bookedSeats\":").append(stats.get("bookedSeats")).append(",");
            json.append("\"totalBookings\":").append(stats.get("totalBookings")).append(",");
            json.append("\"confirmedBookings\":").append(stats.get("confirmedBookings")).append(",");
            json.append("\"cancelledBookings\":").append(stats.get("cancelledBookings"));
            json.append("}");

            sendResponse(exchange, 200, "application/json", json.toString());
        }
    }

    /**
     * Handler for /api/trains and /api/trains?source=...&destination=...
     */
    private class TrainsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            Map<String, String> queryParams = parseQueryParams(exchange.getRequestURI().getQuery());
            String source = queryParams.get("source");
            String destination = queryParams.get("destination");

            ArrayList<Train> trainList;
            if ((source != null && !source.isEmpty()) || (destination != null && !destination.isEmpty())) {
                trainList = service.searchTrains(source, destination);
            } else {
                trainList = service.getAllTrains();
            }

            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < trainList.size(); i++) {
                json.append(serializeTrain(trainList.get(i)));
                if (i < trainList.size() - 1) {
                    json.append(",");
                }
            }
            json.append("]");

            sendResponse(exchange, 200, "application/json", json.toString());
        }
    }

    /**
     * Handler for POST /api/book
     */
    private class BookingHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"success\":false,\"error\":\"Method not allowed\"}");
                return;
            }

            String body = readRequestBody(exchange);
            try {
                // Parse trainNumber
                String trainNumber = extractJsonStringField(body, "trainNumber");
                if (trainNumber == null || trainNumber.isEmpty()) {
                    throw new IllegalArgumentException("Train number is required.");
                }

                // Parse passengers list
                ArrayList<Passenger> passengers = extractPassengersFromJson(body);
                if (passengers.isEmpty()) {
                    throw new IllegalArgumentException("At least one passenger must be provided.");
                }

                // Book ticket via RailwayService
                Booking booking = service.bookTicket(trainNumber, passengers);

                StringBuilder responseJson = new StringBuilder();
                responseJson.append("{\"success\":true,\"message\":\"Ticket booked successfully!\",");
                responseJson.append("\"pnr\":\"").append(booking.getPnrNumber()).append("\",");
                responseJson.append("\"booking\":").append(serializeBooking(booking)).append("}");

                sendResponse(exchange, 200, "application/json", responseJson.toString());
            } catch (Exception ex) {
                String errorMsg = escapeJson(ex.getMessage() != null ? ex.getMessage() : "Booking failed");
                String errorJson = "{\"success\":false,\"error\":\"" + errorMsg + "\"}";
                sendResponse(exchange, 400, "application/json", errorJson);
            }
        }
    }

    /**
     * Handler for GET /api/booking?pnr=...
     */
    private class SingleBookingHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            Map<String, String> queryParams = parseQueryParams(exchange.getRequestURI().getQuery());
            String pnr = queryParams.get("pnr");

            if (pnr == null || pnr.trim().isEmpty()) {
                sendResponse(exchange, 400, "application/json", "{\"success\":false,\"error\":\"PNR parameter is required\"}");
                return;
            }

            Booking booking = service.searchBookingByPNR(pnr.trim());
            if (booking == null) {
                sendResponse(exchange, 404, "application/json", "{\"success\":false,\"error\":\"No booking found for PNR: " + escapeJson(pnr) + "\"}");
                return;
            }

            StringBuilder json = new StringBuilder();
            json.append("{\"success\":true,\"booking\":").append(serializeBooking(booking)).append("}");
            sendResponse(exchange, 200, "application/json", json.toString());
        }
    }

    /**
     * Handler for POST /api/cancel?pnr=... or POST with JSON { "pnr": "..." }
     */
    private class CancelHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"success\":false,\"error\":\"Method not allowed\"}");
                return;
            }

            // PNR can come from query param or JSON body
            Map<String, String> queryParams = parseQueryParams(exchange.getRequestURI().getQuery());
            String pnr = queryParams.get("pnr");

            if (pnr == null || pnr.trim().isEmpty()) {
                String body = readRequestBody(exchange);
                pnr = extractJsonStringField(body, "pnr");
            }

            if (pnr == null || pnr.trim().isEmpty()) {
                sendResponse(exchange, 400, "application/json", "{\"success\":false,\"error\":\"PNR is required for cancellation.\"}");
                return;
            }

            try {
                service.cancelTicket(pnr.trim());
                Booking updated = service.searchBookingByPNR(pnr.trim());
                StringBuilder json = new StringBuilder();
                json.append("{\"success\":true,\"message\":\"Ticket with PNR ")
                    .append(pnr)
                    .append(" has been successfully CANCELLED and seats have been restored.\",");
                json.append("\"booking\":").append(serializeBooking(updated)).append("}");
                sendResponse(exchange, 200, "application/json", json.toString());
            } catch (Exception e) {
                String errorMsg = escapeJson(e.getMessage() != null ? e.getMessage() : "Cancellation failed");
                sendResponse(exchange, 400, "application/json", "{\"success\":false,\"error\":\"" + errorMsg + "\"}");
            }
        }
    }

    /**
     * Handler for GET /api/bookings (Full Booking History)
     */
    private class AllBookingsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            ArrayList<Booking> allBookings = service.getAllBookings();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < allBookings.size(); i++) {
                json.append(serializeBooking(allBookings.get(i)));
                if (i < allBookings.size() - 1) {
                    json.append(",");
                }
            }
            json.append("]");

            sendResponse(exchange, 200, "application/json", json.toString());
        }
    }

    // -------------------------------------------------------------------------
    // Core Java JSON Serialization Helpers (Zero External Jars)
    // -------------------------------------------------------------------------

    private String serializeTrain(Train t) {
        return "{" +
                "\"trainNumber\":\"" + escapeJson(t.getTrainNumber()) + "\"," +
                "\"trainName\":\"" + escapeJson(t.getTrainName()) + "\"," +
                "\"source\":\"" + escapeJson(t.getSource()) + "\"," +
                "\"destination\":\"" + escapeJson(t.getDestination()) + "\"," +
                "\"departureTime\":\"" + escapeJson(t.getDepartureTime()) + "\"," +
                "\"arrivalTime\":\"" + escapeJson(t.getArrivalTime()) + "\"," +
                "\"farePerPassenger\":" + t.getFarePerPassenger() + "," +
                "\"totalSeats\":" + t.getTotalSeats() + "," +
                "\"availableSeats\":" + t.getAvailableSeats() +
                "}";
    }

    private String serializePassenger(Passenger p) {
        return "{" +
                "\"name\":\"" + escapeJson(p.getName()) + "\"," +
                "\"age\":" + p.getAge() + "," +
                "\"gender\":\"" + escapeJson(p.getGender()) + "\"" +
                "}";
    }

    private String serializeBooking(Booking b) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"pnrNumber\":\"").append(escapeJson(b.getPnrNumber())).append("\",");
        sb.append("\"bookingStatus\":\"").append(escapeJson(b.getBookingStatus())).append("\",");
        sb.append("\"bookingDate\":\"").append(escapeJson(b.getBookingDate())).append("\",");
        sb.append("\"numberOfSeats\":").append(b.getNumberOfSeats()).append(",");
        sb.append("\"totalFare\":").append(b.getTotalFare()).append(",");
        sb.append("\"train\":").append(serializeTrain(b.getTrain())).append(",");

        sb.append("\"passengers\":[");
        ArrayList<Passenger> psgrs = b.getPassengers();
        for (int i = 0; i < psgrs.size(); i++) {
            sb.append(serializePassenger(psgrs.get(i)));
            if (i < psgrs.size() - 1) {
                sb.append(",");
            }
        }
        sb.append("]}");
        return sb.toString();
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // -------------------------------------------------------------------------
    // Simple JSON & Query String Parsing Helpers
    // -------------------------------------------------------------------------

    private String extractJsonStringField(String json, String field) {
        Pattern pattern = Pattern.compile("\"" + field + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private ArrayList<Passenger> extractPassengersFromJson(String json) {
        ArrayList<Passenger> passengers = new ArrayList<>();
        int psgrIndex = json.indexOf("\"passengers\"");
        if (psgrIndex == -1) return passengers;

        int arrayStart = json.indexOf("[", psgrIndex);
        int arrayEnd = json.lastIndexOf("]");
        if (arrayStart == -1 || arrayEnd == -1 || arrayEnd <= arrayStart) return passengers;

        String arrayContent = json.substring(arrayStart + 1, arrayEnd);
        // Find individual JSON objects enclosed in { ... }
        Pattern objPattern = Pattern.compile("\\{([^}]+)\\}");
        Matcher objMatcher = objPattern.matcher(arrayContent);

        while (objMatcher.find()) {
            String objText = objMatcher.group(1);
            String name = extractStringValue(objText, "name");
            int age = extractIntValue(objText, "age", 0);
            String gender = extractStringValue(objText, "gender");

            if (name != null) {
                passengers.add(new Passenger(name, age, gender != null ? gender : "Other"));
            }
        }
        return passengers;
    }

    private String extractStringValue(String content, String key) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher m = p.matcher(content);
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }

    private int extractIntValue(String content, String key, int defaultValue) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*(\\d+)");
        Matcher m = p.matcher(content);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {}
        }
        return defaultValue;
    }

    private Map<String, String> parseQueryParams(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;

        String[] pairs = query.split("&");
        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                try {
                    String k = URLDecoder.decode(kv[0], StandardCharsets.UTF_8.name());
                    String v = URLDecoder.decode(kv[1], StandardCharsets.UTF_8.name());
                    map.put(k, v);
                } catch (Exception ignored) {}
            }
        }
        return map;
    }

    private String readRequestBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[1024];
        int nRead;
        while ((nRead = is.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }
        return buffer.toString(StandardCharsets.UTF_8.name());
    }

    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private void sendResponse(HttpExchange exchange, int statusCode, String contentType, String content) throws IOException {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        sendResponse(exchange, statusCode, contentType, bytes);
    }

    private void sendResponse(HttpExchange exchange, int statusCode, String contentType, byte[] bytes) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private byte[] readFileToBytes(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int read;
            while ((read = fis.read(buf)) != -1) {
                baos.write(buf, 0, read);
            }
            return baos.toByteArray();
        }
    }

    private String getMimeType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html";
        if (lower.endsWith(".css")) return "text/css";
        if (lower.endsWith(".js")) return "application/javascript";
        if (lower.endsWith(".json")) return "application/json";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".ico")) return "image/x-icon";
        return "text/plain";
    }
}
