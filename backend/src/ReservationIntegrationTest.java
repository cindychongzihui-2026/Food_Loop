import java.time.LocalDateTime;

import model.Student;
import model.Cafeteria;
import model.FoodItem;
import model.Reservation;
import model.ReservationStatus;

import service.FoodService;
import service.NotificationService;
import service.ReservationService;

import exception.InvalidReservationException;
import exception.InvalidQuantityException;
import exception.InsufficientStockException;

public class ReservationIntegrationTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(
            boolean condition, String message) {

        if (condition) {

            passed++;
            System.out.println("PASS: " + message);

        } else {

            failed++;
            System.out.println("FAIL: " + message);
        }
    }

    public static void main(String[] args) throws Exception {

        // Initialize services
        FoodService foodService = new FoodService();

        NotificationService notificationService = new NotificationService();

        notificationService.load();

        ReservationService reservationService = new ReservationService(
                foodService, notificationService);

        reservationService.load();

        // Create test users
        Student student = new Student(
                "TEST-S001",
                "Test Student",
                "student@example.com",
                "dummy",
                true,
                "MAT001");

        Student inactiveStudent = new Student(
                "TEST-S002",
                "Inactive Student",
                "inactive@example.com",
                "dummy",
                false,
                "MAT002");

        Cafeteria cafe = new Cafeteria(
                "TEST-C001",
                "Test Cafe Owner",
                "cafe@example.com",
                "dummy",
                true,
                "Test Cafe",
                "UM");

        System.out.println("\n=== FOOD CREATION ===");

        LocalDateTime now = LocalDateTime.now();

        FoodItem food = new FoodItem(
                "TEMP001",
                cafe.getUserId(),
                "Nasi Lemak",
                "Surplus nasi lemak",
                "Meal",
                800,
                400,
                10,
                10,
                now.minusHours(1),
                now.plusHours(3),
                "None",
                "Halal",
                true);

        FoodItem savedFood = foodService.addFood(cafe, food);

        String foodId = savedFood.getFoodId();

        check(
                savedFood.getAvailableQuantity() == 10,
                "Initial food stock is 10");

        int studentNotificationsBefore = notificationService.listFor(student).length;

        int cafeNotificationsBefore = notificationService.listFor(cafe).length;

        System.out.println("\n=== SUCCESSFUL RESERVATION ===");

        Reservation r = reservationService.reserve(
                student, foodId, 3);

        check(
                foodService.findById(foodId)
                        .getAvailableQuantity() == 7,
                "Stock deducted from 10 to 7");

        check(
                reservationService.findById(
                        r.getReservationId()) != null,
                "Reservation stored in array");

        check(
                r.getStatus() == ReservationStatus.RESERVED,
                "Reservation status is RESERVED");

        check(
                r.getQuantity() == 3,
                "Correct reservation quantity");

        check(
                r.getOriginalUnitPriceCents() == 800,
                "Correct original price snapshot");

        check(
                r.getReservedUnitPriceCents() == 400,
                "Correct discounted price snapshot");

        check(
                r.getTotalPriceCents() == 1200,
                "Total reservation price is RM12.00");

        check(
                r.getStudentId().equals(student.getUserId()),
                "Correct student ID");

        check(
                r.getCafeteriaId().equals(cafe.getUserId()),
                "Correct cafeteria ID");

        check(
                r.getFoodId().equals(foodId),
                "Correct food ID");

        check(
                r.getCollectionDeadline().equals(
                        savedFood.getCollectionDeadline()),
                "Correct collection deadline");

        check(
                r.getCollectedAt() == null,
                "CollectedAt is null");

        System.out.println("\n=== NOTIFICATIONS ===");

        check(
                notificationService.listFor(student).length == studentNotificationsBefore + 1,
                "Student receives reservation notification");

        check(
                notificationService.listFor(cafe).length == cafeNotificationsBefore + 1,
                "Cafeteria receives reservation notification");

        int reservationCountBefore = reservationService.listFor(student).length;

        System.out.println("\n=== INVALID RESERVATIONS ===");

        try {

            reservationService.reserve(student, foodId, 8);

            check(false, "Insufficient stock rejected");

        } catch (InsufficientStockException e) {

            check(true, "Insufficient stock rejected");
        }

        try {

            reservationService.reserve(student, foodId, 0);

            check(false, "Zero quantity rejected");

        } catch (InvalidQuantityException e) {

            check(true, "Zero quantity rejected");
        }

        try {

            reservationService.reserve(student, foodId, -2);

            check(false, "Negative quantity rejected");

        } catch (InvalidQuantityException e) {

            check(true, "Negative quantity rejected");
        }

        try {

            reservationService.reserve(
                    student, "NON-EXISTENT", 1);

            check(false, "Non-existent food rejected");

        } catch (InvalidReservationException e) {

            check(true, "Non-existent food rejected");
        }

        try {

            reservationService.reserve(cafe, foodId, 1);

            check(false, "Cafeteria reservation rejected");

        } catch (InvalidReservationException e) {

            check(true, "Cafeteria reservation rejected");
        }

        try {

            reservationService.reserve(
                    inactiveStudent, foodId, 1);

            check(false, "Inactive student rejected");

        } catch (InvalidReservationException e) {

            check(true, "Inactive student rejected");
        }

        System.out.println("\n=== DATA CONSISTENCY ===");

        check(
                foodService.findById(foodId)
                        .getAvailableQuantity() == 7,
                "Invalid requests do not change stock");

        check(
                reservationService.listFor(student).length == reservationCountBefore,
                "Invalid requests do not create reservations");

        check(
                notificationService.listFor(student).length == studentNotificationsBefore + 1,
                "Invalid requests do not notify student");

        check(
                notificationService.listFor(cafe).length == cafeNotificationsBefore + 1,
                "Invalid requests do not notify cafeteria");

        System.out.println("\n=== PERSISTENCE TEST ===");

        // Create new service instances to reload files
        FoodService reloadedFoodService = new FoodService();

        NotificationService reloadedNotificationService = new NotificationService();

        reloadedNotificationService.load();

        ReservationService reloadedReservationService = new ReservationService(
                reloadedFoodService,
                reloadedNotificationService);

        reloadedReservationService.load();

        FoodItem reloadedFood = reloadedFoodService.findById(foodId);

        Reservation reloadedReservation = reloadedReservationService.findById(
                r.getReservationId());

        check(
                reloadedFood.getAvailableQuantity() == 7,
                "Food stock persisted correctly");

        check(
                reloadedReservation != null,
                "Reservation reloaded successfully");

        if (reloadedReservation != null) {

            check(
                    reloadedReservation.getStatus() == ReservationStatus.RESERVED,
                    "Reservation status persisted correctly");

            check(
                    reloadedReservation.getQuantity() == 3,
                    "Reservation quantity persisted correctly");

            check(
                    reloadedReservation.getTotalPriceCents() == 1200,
                    "Reservation price persisted correctly");
        }

        check(
                reloadedNotificationService
                        .listFor(student).length == studentNotificationsBefore + 1,
                "Student notification persisted");

        check(
                reloadedNotificationService
                        .listFor(cafe).length == cafeNotificationsBefore + 1,
                "Cafeteria notification persisted");

        System.out.println("\n=== TEST SUMMARY ===");

        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {

            System.exit(1);
        }
    }
}