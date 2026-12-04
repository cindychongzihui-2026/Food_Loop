import java.time.LocalDateTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

import model.Student;
import model.Cafeteria;
import model.FoodItem;
import model.Reservation;
import model.ReservationStatus;

import service.FoodService;
import service.NotificationService;
import service.ReservationService;

public class NotificationFailureTest {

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

        Scanner input = new Scanner(System.in);

        if (args.length != 1) {
            System.out.println("Use N1 or N2.");
            System.exit(1);
        }

        String test = args[0];

        if (!test.equals("N1") && !test.equals("N2")) {
            System.out.println("Invalid test option.");
            System.exit(1);
        }

        FoodService foodService = new FoodService();

        NotificationService notificationService = new NotificationService();

        notificationService.load();

        ReservationService reservationService = new ReservationService(
                foodService, notificationService);

        reservationService.load();

        Student student = new Student(
                "TEST-S001",
                "Test Student",
                "student@example.com",
                "dummy",
                true,
                "MAT001");

        Cafeteria cafe = new Cafeteria(
                "TEST-C001",
                "Test Cafe Owner",
                "cafe@example.com",
                "dummy",
                true,
                "Test Cafe",
                "UM");

        LocalDateTime now = LocalDateTime.now();

        FoodItem food = new FoodItem(
                "TEMP001",
                cafe.getUserId(),
                "Nasi Lemak",
                "Surplus food",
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

        food = foodService.addFood(cafe, food);

        String foodId = food.getFoodId();

        Reservation r = null;

        if (test.equals("N2")) {

            r = reservationService.reserve(
                    student, foodId, 3);
        }

        int expectedInitialStock = test.equals("N1") ? 10 : 7;

        int expectedFinalStock = test.equals("N1") ? 7 : 10;

        ReservationStatus expectedStatus = test.equals("N1")
                ? ReservationStatus.RESERVED
                : ReservationStatus.CANCELLED;

        int studentNotifications = notificationService.listFor(student).length;

        int cafeNotifications = notificationService.listFor(cafe).length;

        Path notificationPath = Path.of("data", "notifications.txt");

        String originalNotifications = Files.readString(notificationPath);

        System.out.println("\n=== TEST " + test + " ===");

        check(
                foodService.findById(foodId)
                        .getAvailableQuantity() == expectedInitialStock,
                "Correct initial stock");

        System.out.println("Lock data/notifications.txt");

        System.out.println(
                "Press ENTER after locking the file.");

        input.nextLine();

        if (test.equals("N1")) {

            r = reservationService.reserve(
                    student, foodId, 3);

        } else {

            r = reservationService.cancel(
                    student, r.getReservationId());
        }

        String reservationId = r.getReservationId();

        check(
                r.getStatus() == expectedStatus,
                "Operation succeeds despite notification failure");

        check(
                foodService.findById(foodId)
                        .getAvailableQuantity() == expectedFinalStock,
                "Correct final stock");

        check(
                reservationService.listFor(student).length == 1,
                "Reservation retained in memory");

        check(
                reservationService.findById(reservationId)
                        .getStatus() == expectedStatus,
                "Correct reservation status in memory");

        check(
                notificationService.listFor(student).length == studentNotifications,
                "No new student notification");

        check(
                notificationService.listFor(cafe).length == cafeNotifications,
                "No new cafeteria notification");

        System.out.println(
                "\nUnlock the file and press ENTER again.");

        input.nextLine();

        check(
                Files.readString(notificationPath)
                        .equals(originalNotifications),
                "Notification file unchanged");

        FoodService reloadedFoodService = new FoodService();

        NotificationService reloadedNotificationService = new NotificationService();

        reloadedNotificationService.load();

        ReservationService reloadedReservationService = new ReservationService(
                reloadedFoodService,
                reloadedNotificationService);

        reloadedReservationService.load();

        check(
                reloadedFoodService.findById(foodId)
                        .getAvailableQuantity() == expectedFinalStock,
                "Reloaded stock is correct");

        check(
                reloadedReservationService
                        .findById(reservationId)
                        .getStatus() == expectedStatus,
                "Reloaded reservation status is correct");

        check(
                reloadedNotificationService
                        .listFor(student).length == studentNotifications,
                "Reloaded student notifications unchanged");

        check(
                reloadedNotificationService
                        .listFor(cafe).length == cafeNotifications,
                "Reloaded cafeteria notifications unchanged");

        System.out.println("\n=== TEST SUMMARY ===");

        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }
}