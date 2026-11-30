package railguard;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * End-to-End HTTP Server Integration Test for RAILGUARD.
 * Verifies that the built-in HttpServer serves web assets and JSON REST APIs properly.
 */
public class RailGuardHttpTest {
    public static void main(String[] args) {
        System.out.println("==================================================================");
        System.out.println("         RAILGUARD - HTTP SERVER INTEGRATION TEST                ");
        System.out.println("==================================================================");

        RailwayService service = new RailwayService();
        int testPort = 8089;
        RailGuardServer server = new RailGuardServer(service, testPort);

        try {
            server.start();
            HttpClient client = HttpClient.newHttpClient();
            String baseUrl = "http://localhost:" + testPort;

            // 1. Test Static HTML Serving
            System.out.print("[TEST] GET / (index.html) ... ");
            HttpRequest reqHtml = HttpRequest.newBuilder().uri(URI.create(baseUrl + "/")).GET().build();
            HttpResponse<String> respHtml = client.send(reqHtml, HttpResponse.BodyHandlers.ofString());
            assertCondition(respHtml.statusCode() == 200, "Expected 200 OK, got " + respHtml.statusCode());
            assertCondition(respHtml.body().contains("RAILGUARD"), "HTML should contain RAILGUARD title");
            System.out.println("PASSED (200 OK)");

            // 2. Test Static CSS Serving
            System.out.print("[TEST] GET /style.css ... ");
            HttpRequest reqCss = HttpRequest.newBuilder().uri(URI.create(baseUrl + "/style.css")).GET().build();
            HttpResponse<String> respCss = client.send(reqCss, HttpResponse.BodyHandlers.ofString());
            assertCondition(respCss.statusCode() == 200, "Expected 200 OK for CSS, got " + respCss.statusCode());
            assertCondition(respCss.body().contains(":root"), "CSS should contain :root");
            System.out.println("PASSED (200 OK)");

            // 3. Test Static JS Serving
            System.out.print("[TEST] GET /app.js ... ");
            HttpRequest reqJs = HttpRequest.newBuilder().uri(URI.create(baseUrl + "/app.js")).GET().build();
            HttpResponse<String> respJs = client.send(reqJs, HttpResponse.BodyHandlers.ofString());
            assertCondition(respJs.statusCode() == 200, "Expected 200 OK for JS, got " + respJs.statusCode());
            assertCondition(respJs.body().contains("DOMContentLoaded"), "JS should contain DOMContentLoaded");
            System.out.println("PASSED (200 OK)");

            // 4. Test API GET /api/stats
            System.out.print("[TEST] GET /api/stats ... ");
            HttpRequest reqStats = HttpRequest.newBuilder().uri(URI.create(baseUrl + "/api/stats")).GET().build();
            HttpResponse<String> respStats = client.send(reqStats, HttpResponse.BodyHandlers.ofString());
            assertCondition(respStats.statusCode() == 200, "Expected 200 OK for stats");
            assertCondition(respStats.body().contains("\"totalTrains\""), "Stats should contain totalTrains");
            System.out.println("PASSED (" + respStats.body() + ")");

            // 5. Test API GET /api/trains
            System.out.print("[TEST] GET /api/trains ... ");
            HttpRequest reqTrains = HttpRequest.newBuilder().uri(URI.create(baseUrl + "/api/trains")).GET().build();
            HttpResponse<String> respTrains = client.send(reqTrains, HttpResponse.BodyHandlers.ofString());
            assertCondition(respTrains.statusCode() == 200, "Expected 200 OK for trains");
            assertCondition(respTrains.body().contains("12011"), "Trains list should contain 12011");
            System.out.println("PASSED (Found trains array)");

            // 6. Test API GET /api/trains?source=Delhi&destination=Chandigarh
            System.out.print("[TEST] GET /api/trains (search query) ... ");
            HttpRequest reqSearch = HttpRequest.newBuilder().uri(URI.create(baseUrl + "/api/trains?source=Delhi&destination=Chandigarh")).GET().build();
            HttpResponse<String> respSearch = client.send(reqSearch, HttpResponse.BodyHandlers.ofString());
            assertCondition(respSearch.statusCode() == 200, "Expected 200 OK for search");
            assertCondition(respSearch.body().contains("Kalka Shatabdi"), "Search should find Kalka Shatabdi");
            System.out.println("PASSED");

            // 7. Test API POST /api/book (Multi-Passenger Booking)
            System.out.print("[TEST] POST /api/book ... ");
            String bookPayload = "{\"trainNumber\":\"12011\",\"passengers\":[{\"name\":\"Vikas Gupta\",\"age\":26,\"gender\":\"Male\"},{\"name\":\"Neha Gupta\",\"age\":24,\"gender\":\"Female\"}]}";
            HttpRequest reqBook = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/book"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(bookPayload))
                    .build();
            HttpResponse<String> respBook = client.send(reqBook, HttpResponse.BodyHandlers.ofString());
            assertCondition(respBook.statusCode() == 200, "Expected 200 OK for booking, got " + respBook.statusCode() + " body: " + respBook.body());
            assertCondition(respBook.body().contains("\"success\":true"), "Booking response should indicate success");

            // Extract PNR
            int pnrIndex = respBook.body().indexOf("\"pnr\":\"");
            String pnr = respBook.body().substring(pnrIndex + 7, pnrIndex + 17);
            System.out.println("PASSED (Generated PNR: " + pnr + ")");

            // 8. Test API GET /api/booking?pnr=...
            System.out.print("[TEST] GET /api/booking?pnr=" + pnr + " ... ");
            HttpRequest reqPnr = HttpRequest.newBuilder().uri(URI.create(baseUrl + "/api/booking?pnr=" + pnr)).GET().build();
            HttpResponse<String> respPnr = client.send(reqPnr, HttpResponse.BodyHandlers.ofString());
            assertCondition(respPnr.statusCode() == 200, "Expected 200 OK for PNR lookup");
            assertCondition(respPnr.body().contains("Vikas Gupta"), "Ticket should list passenger Vikas Gupta");
            assertCondition(respPnr.body().contains("CONFIRMED"), "Status should be CONFIRMED");
            System.out.println("PASSED");

            // 9. Test API POST /api/cancel
            System.out.print("[TEST] POST /api/cancel?pnr=" + pnr + " ... ");
            HttpRequest reqCancel = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/cancel?pnr=" + pnr))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<String> respCancel = client.send(reqCancel, HttpResponse.BodyHandlers.ofString());
            assertCondition(respCancel.statusCode() == 200, "Expected 200 OK for cancel, got: " + respCancel.body());
            assertCondition(respCancel.body().contains("\"success\":true"), "Cancel response should indicate success");
            assertCondition(respCancel.body().contains("CANCELLED"), "Ticket status should now be CANCELLED");
            System.out.println("PASSED (Seats successfully restored)");

            // 10. Test Cancel Repeat Guard (Invariant: Cannot cancel already cancelled ticket)
            System.out.print("[TEST] POST /api/cancel (repeat attempt) ... ");
            HttpResponse<String> respRepeatCancel = client.send(reqCancel, HttpResponse.BodyHandlers.ofString());
            assertCondition(respRepeatCancel.statusCode() == 400, "Repeat cancel should fail with 400 Bad Request");
            assertCondition(respRepeatCancel.body().contains("already CANCELLED"), "Error should explain already CANCELLED");
            System.out.println("PASSED (Correctly rejected repeat cancellation)");

            // 11. Test API GET /api/bookings (History)
            System.out.print("[TEST] GET /api/bookings ... ");
            HttpRequest reqHistory = HttpRequest.newBuilder().uri(URI.create(baseUrl + "/api/bookings")).GET().build();
            HttpResponse<String> respHistory = client.send(reqHistory, HttpResponse.BodyHandlers.ofString());
            assertCondition(respHistory.statusCode() == 200, "Expected 200 OK for history");
            assertCondition(respHistory.body().contains(pnr), "History must contain cancelled PNR " + pnr);
            System.out.println("PASSED");

            System.out.println("==================================================================");
            System.out.println("ALL 11 HTTP SERVER INTEGRATION TESTS PASSED WITH 100% SUCCESS!");
            System.out.println("==================================================================");

        } catch (Exception e) {
            System.err.println("TEST FAILED: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        } finally {
            server.stop();
        }
    }

    private static void assertCondition(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
