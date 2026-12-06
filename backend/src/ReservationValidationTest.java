import api.ReservationHandler;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import model.Student;
import model.Cafeteria;
import model.Admin;
import model.User;
import model.FoodItem;
import model.Reservation;
import model.ReservationStatus;
import model.Notification;

import service.ReservationService;
import service.NotificationService;
import service.FoodService;

import exception.InvalidReservationException;
import exception.InvalidQuantityException;
import exception.InsufficientStockException;
import exception.StorageFullException;

import java.time.LocalDateTime;
import java.lang.reflect.Method;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;

public class ReservationValidationTest {

        private static int passed = 0;
        private static int failed = 0;

        private static void check(String testName,
                        boolean condition) {

                if (condition) {
                        passed++;
                        System.out.println("PASS: " + testName);
                } else {
                        failed++;
                        System.out.println("FAIL: " + testName);
                }
        }

        private static void expectException(
                        String testName,
                        Class<?> expectedException,
                        Method method,
                        Object target,
                        Object... arguments) {

                try {

                        method.invoke(target, arguments);

                        check(testName, false);

                } catch (InvocationTargetException e) {

                        check(testName,
                                        expectedException.isInstance(e.getCause()));

                } catch (Exception e) {

                        check(testName, false);
                        System.out.println(e.getMessage());
                }
        }

        private static void testApiRequest(
                        HttpClient client,
                        String url,
                        String testName,
                        String body,
                        int expectedStatus) throws Exception {

                HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create(url))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(body))
                                .build();

                HttpResponse<String> response = client.send(
                                request,
                                HttpResponse.BodyHandlers.ofString());

                check(
                                testName,
                                response.statusCode() == expectedStatus
                                                && (expectedStatus != 200
                                                                || response.body().equals("F001|2")));
        }

        private static void testApiValidation(
                        ReservationService service) throws Exception {

                System.out.println("\n=== API REQUEST VALIDATION ===");

                ReservationHandler handler = new ReservationHandler(null, service, null, null, null);

                Method readJson = ReservationHandler.class.getDeclaredMethod(
                                "readJson", HttpExchange.class);

                Method getFoodId = ReservationHandler.class.getDeclaredMethod(
                                "getFoodId", JsonObject.class);

                Method getQuantity = ReservationHandler.class.getDeclaredMethod(
                                "getQuantity", JsonObject.class);

                readJson.setAccessible(true);
                getFoodId.setAccessible(true);
                getQuantity.setAccessible(true);

                HttpServer server = HttpServer.create(
                                new InetSocketAddress("127.0.0.1", 0), 0);

                server.createContext("/test", exchange -> {

                        int status;
                        String result;

                        try {

                                JsonObject body = (JsonObject) readJson.invoke(handler, exchange);

                                String foodId = (String) getFoodId.invoke(handler, body);

                                int quantity = (Integer) getQuantity.invoke(handler, body);

                                status = 200;
                                result = foodId + "|" + quantity;

                        } catch (InvocationTargetException e) {

                                if (e.getCause() instanceof IllegalArgumentException) {
                                        status = 400;
                                        result = e.getCause().getMessage();
                                } else {
                                        status = 500;
                                        result = "Unexpected error";
                                }

                        } catch (Exception e) {

                                status = 500;
                                result = "Unexpected error";
                        }

                        byte[] data = result.getBytes(StandardCharsets.UTF_8);

                        exchange.sendResponseHeaders(status, data.length);

                        try (var output = exchange.getResponseBody()) {
                                output.write(data);
                        }
                });

                server.start();

                try {

                        String url = "http://127.0.0.1:"
                                        + server.getAddress().getPort()
                                        + "/test";

                        HttpClient client = HttpClient.newHttpClient();

                        testApiRequest(
                                        client, url,
                                        "Valid JSON request accepted",
                                        "{\"foodId\":\"F001\",\"quantity\":2}",
                                        200);

                        testApiRequest(
                                        client, url,
                                        "Invalid JSON request rejected",
                                        "{foodId:\"F001\",quantity:2}",
                                        400);

                        testApiRequest(
                                        client, url,
                                        "Missing food ID rejected",
                                        "{\"quantity\":2}",
                                        400);

                        testApiRequest(
                                        client, url,
                                        "Empty food ID rejected",
                                        "{\"foodId\":\"  \",\"quantity\":2}",
                                        400);

                        testApiRequest(
                                        client, url,
                                        "Missing quantity rejected",
                                        "{\"foodId\":\"F001\"}",
                                        400);

                        testApiRequest(
                                        client, url,
                                        "Decimal quantity rejected",
                                        "{\"foodId\":\"F001\",\"quantity\":1.5}",
                                        400);

                        testApiRequest(
                                        client, url,
                                        "String quantity rejected",
                                        "{\"foodId\":\"F001\",\"quantity\":\"2\"}",
                                        400);

                        testApiRequest(
                                        client, url,
                                        "Integer overflow rejected",
                                        "{\"foodId\":\"F001\",\"quantity\":2147483648}",
                                        400);

                } finally {

                        server.stop(0);
                }
        }

        public static void main(String[] args) throws Exception {

                NotificationService notificationService = new NotificationService();

                FoodService foodService = new FoodService();

                ReservationService service = new ReservationService(foodService, notificationService);

                Student alice = new Student(
                                "U001", "Alice",
                                "alice@example.com",
                                "dummy", true, "S001");

                Student inactiveStudent = new Student(
                                "U002", "Inactive Student",
                                "inactive@example.com",
                                "dummy", false, "S002");

                Cafeteria cafe = new Cafeteria(
                                "C001", "Cafe Owner",
                                "cafe@example.com",
                                "dummy", true,
                                "Campus Cafe", "UM");

                Admin admin = new Admin(
                                "A001", "Admin",
                                "admin@example.com",
                                "dummy", true);

                LocalDateTime now = LocalDateTime.now();

                FoodItem validFood = new FoodItem(
                                "F001", "C001",
                                "Nasi Lemak", "Surplus food",
                                "Meal", 800, 400,
                                10, 5,
                                now.minusHours(1),
                                now.plusHours(3),
                                "None", "None", true);

                FoodItem inactiveFood = new FoodItem(
                                "F002", "C001",
                                "Fried Rice", "Surplus food",
                                "Meal", 800, 400,
                                10, 5,
                                now.minusHours(1),
                                now.plusHours(3),
                                "None", "None", false);

                FoodItem expiredFood = new FoodItem(
                                "F003", "C001",
                                "Sandwich", "Surplus food",
                                "Meal", 600, 300,
                                10, 5,
                                now.minusHours(5),
                                now.minusHours(1),
                                "None", "None", true);

                Method validateStudent = ReservationService.class.getDeclaredMethod(
                                "validateStudent", User.class);

                validateStudent.setAccessible(true);

                Method validateFood = ReservationService.class.getDeclaredMethod(
                                "validateFood",
                                FoodItem.class, int.class);

                validateFood.setAccessible(true);

                // STUDENT VALIDATION

                System.out.println("\n=== STUDENT VALIDATION ===");

                try {
                        validateStudent.invoke(service, alice);
                        check("Active student accepted", true);
                } catch (Exception e) {
                        check("Active student accepted", false);
                }

                expectException(
                                "Inactive student rejected",
                                InvalidReservationException.class,
                                validateStudent, service, inactiveStudent);

                expectException(
                                "Cafeteria rejected",
                                InvalidReservationException.class,
                                validateStudent, service, cafe);

                expectException(
                                "Admin rejected",
                                InvalidReservationException.class,
                                validateStudent, service, admin);

                expectException(
                                "Null user rejected",
                                InvalidReservationException.class,
                                validateStudent, service, (Object) null);

                // FOOD VALIDATION

                System.out.println("\n=== FOOD VALIDATION ===");

                try {
                        validateFood.invoke(service, validFood, 2);
                        check("Valid food and quantity accepted", true);
                } catch (Exception e) {
                        check("Valid food and quantity accepted", false);
                }

                expectException(
                                "Zero quantity rejected",
                                InvalidQuantityException.class,
                                validateFood, service, validFood, 0);

                expectException(
                                "Negative quantity rejected",
                                InvalidQuantityException.class,
                                validateFood, service, validFood, -1);

                expectException(
                                "Non-existent food rejected",
                                InvalidReservationException.class,
                                validateFood, service, null, 2);

                expectException(
                                "Inactive food rejected",
                                InvalidReservationException.class,
                                validateFood, service, inactiveFood, 2);

                expectException(
                                "Expired food rejected",
                                InvalidReservationException.class,
                                validateFood, service, expiredFood, 2);

                expectException(
                                "Insufficient stock rejected",
                                InsufficientStockException.class,
                                validateFood, service, validFood, 6);

                // RESERVATION CREATION

                System.out.println("\n=== RESERVATION CREATION ===");

                Method createReservation = ReservationService.class.getDeclaredMethod(
                                "createReservation",
                                User.class,
                                FoodItem.class,
                                int.class);

                createReservation.setAccessible(true);

                Reservation r1 = (Reservation) createReservation.invoke(
                                service, alice, validFood, 2);

                Reservation r2 = (Reservation) createReservation.invoke(
                                service, alice, validFood, 1);

                // Test 13: Unique reservation ID

                check(
                                "Unique reservation ID",
                                r1.getReservationId().startsWith("R-")
                                                && r2.getReservationId().startsWith("R-")
                                                && !r1.getReservationId().equals(
                                                                r2.getReservationId()));

                // Test 14: Student and cafeteria IDs

                check(
                                "Correct student and cafeteria IDs",
                                r1.getStudentId().equals(alice.getUserId())
                                                && r1.getCafeteriaId().equals(
                                                                validFood.getCafeteriaId()));

                // Test 15: Food ID and quantity

                check(
                                "Correct food ID and quantity",
                                r1.getFoodId().equals(validFood.getFoodId())
                                                && r1.getQuantity() == 2);

                // Test 16: Price snapshot

                check(
                                "Correct price snapshot",
                                r1.getOriginalUnitPriceCents() == 800
                                                && r1.getReservedUnitPriceCents() == 400
                                                && r1.getTotalPriceCents() == 800);

                // Test 17: Collection deadline

                check(
                                "Correct collection deadline",
                                r1.getCollectionDeadline().equals(
                                                validFood.getCollectionDeadline()));

                // Test 18: Initial reservation status

                check(
                                "Initial status is RESERVED",
                                r1.getStatus() == ReservationStatus.RESERVED);

                // Test 19: Collection time

                check(
                                "CollectedAt is null",
                                r1.getCollectedAt() == null);

                // CANCELLATION VALIDATION

                System.out.println("\n=== CANCELLATION VALIDATION ===");

                Student bob = new Student(
                                "U003", "Bob",
                                "bob@example.com",
                                "dummy", true, "S003");

                Reservation collectedReservation = new Reservation(
                                "TEST-COLLECTED", "U001", "F001", "C001",
                                2, 800, 400,
                                now.minusHours(1),
                                now.plusHours(3),
                                now,
                                ReservationStatus.COLLECTED);

                Reservation cancelledReservation = new Reservation(
                                "TEST-CANCELLED", "U001", "F001", "C001",
                                2, 800, 400,
                                now.minusHours(1),
                                now.plusHours(3),
                                null,
                                ReservationStatus.CANCELLED);

                Reservation expiredReservation = new Reservation(
                                "TEST-EXPIRED", "U001", "F001", "C001",
                                2, 800, 400,
                                now.minusHours(5),
                                now.minusHours(1),
                                null,
                                ReservationStatus.EXPIRED);

                Reservation overdueReservation = new Reservation(
                                "TEST-OVERDUE", "U001", "F001", "C001",
                                2, 800, 400,
                                now.minusHours(5),
                                now.minusHours(1),
                                null,
                                ReservationStatus.RESERVED);

                Field reservationsField = ReservationService.class.getDeclaredField(
                                "reservations");

                reservationsField.setAccessible(true);

                Reservation[] testReservations = (Reservation[]) reservationsField.get(service);

                testReservations[0] = r1;
                testReservations[1] = collectedReservation;
                testReservations[2] = cancelledReservation;
                testReservations[3] = expiredReservation;
                testReservations[4] = overdueReservation;

                Field countField = ReservationService.class.getDeclaredField(
                                "reservationCount");

                countField.setAccessible(true);

                countField.setInt(service, 5);

                Method validateCancellation = ReservationService.class.getDeclaredMethod(
                                "validateCancellation",
                                User.class,
                                String.class);

                validateCancellation.setAccessible(true);

                // Test 20: Valid cancellation

                try {

                        Reservation result = (Reservation) validateCancellation.invoke(
                                        service,
                                        alice,
                                        r1.getReservationId());

                        check("Valid cancellation accepted",
                                        result == r1
                                                        && r1.getStatus() == ReservationStatus.RESERVED);

                } catch (Exception e) {

                        check("Valid cancellation accepted", false);
                }

                // Test 21: Wrong student

                expectException(
                                "Other student's reservation rejected",
                                InvalidReservationException.class,
                                validateCancellation, service,
                                bob, r1.getReservationId());

                // Test 22: Reservation not found

                expectException(
                                "Non-existent reservation rejected",
                                InvalidReservationException.class,
                                validateCancellation, service,
                                alice, "DOES-NOT-EXIST");

                // Test 23: Already collected

                expectException(
                                "Collected reservation rejected",
                                InvalidReservationException.class,
                                validateCancellation, service,
                                alice, "TEST-COLLECTED");

                // Test 24: Already cancelled

                expectException(
                                "Cancelled reservation rejected",
                                InvalidReservationException.class,
                                validateCancellation, service,
                                alice, "TEST-CANCELLED");

                // Test 25: Already expired

                expectException(
                                "Expired reservation rejected",
                                InvalidReservationException.class,
                                validateCancellation, service,
                                alice, "TEST-EXPIRED");

                // Test 26: Deadline passed

                expectException(
                                "Passed deadline rejected",
                                InvalidReservationException.class,
                                validateCancellation, service,
                                alice, "TEST-OVERDUE");

                // STORAGE CAPACITY

                System.out.println("\n=== STORAGE CAPACITY ===");

                Method checkCapacity = ReservationService.class.getDeclaredMethod(
                                "checkCapacity");

                checkCapacity.setAccessible(true);

                countField.setInt(service, testReservations.length);

                expectException(
                                "Full reservation array rejected",
                                StorageFullException.class,
                                checkCapacity, service);

                countField.setInt(service, 5);

                // AUTOMATIC NOTIFICATIONS

                System.out.println("\n=== AUTOMATIC NOTIFICATIONS ===");

                Method notifyCreated = ReservationService.class.getDeclaredMethod(
                                "notifyReservationCreated",
                                Reservation.class);

                notifyCreated.setAccessible(true);

                notifyCreated.invoke(service, r1);

                Notification[] studentNotifications = notificationService.listFor(alice);

                Notification[] cafeNotifications = notificationService.listFor(cafe);

                check(
                                "Reservation notifications generated correctly",
                                studentNotifications.length == 1
                                                && cafeNotifications.length == 1
                                                && studentNotifications[0].getMessage()
                                                                .contains(r1.getReservationId())
                                                && cafeNotifications[0].getMessage()
                                                                .contains(r1.getReservationId())
                                                && studentNotifications[0].getMessage()
                                                                .contains("created successfully")
                                                && cafeNotifications[0].getMessage()
                                                                .contains("new reservation"));

                Method notifyCancelled = ReservationService.class.getDeclaredMethod(
                                "notifyReservationCancelled",
                                Reservation.class);

                notifyCancelled.setAccessible(true);

                notifyCancelled.invoke(service, r1);

                studentNotifications = notificationService.listFor(alice);

                cafeNotifications = notificationService.listFor(cafe);

                check(
                                "Cancellation notifications generated correctly",
                                studentNotifications.length == 2
                                                && cafeNotifications.length == 2
                                                && studentNotifications[1].getMessage()
                                                                .contains(r1.getReservationId())
                                                && cafeNotifications[1].getMessage()
                                                                .contains(r1.getReservationId())
                                                && studentNotifications[1].getMessage()
                                                                .contains("cancelled")
                                                && cafeNotifications[1].getMessage()
                                                                .contains("cancelled"));

                Method sendNotification = ReservationService.class.getDeclaredMethod(
                                "sendNotification",
                                String.class,
                                String.class);

                sendNotification.setAccessible(true);

                try {

                        sendNotification.invoke(
                                        service,
                                        alice.getUserId(),
                                        "");

                        check(
                                        "Notification failure handled",
                                        notificationService.listFor(alice).length == 2);

                } catch (Exception e) {

                        check("Notification failure handled", false);
                }

                testApiValidation(service);

                // TEST SUMMARY

                System.out.println("\n=== TEST SUMMARY ===");
                System.out.println("Passed: " + passed);
                System.out.println("Failed: " + failed);
                System.out.println("Total: " + (passed + failed));

                if (failed > 0) {
                        System.exit(1);
                }
        }
}
