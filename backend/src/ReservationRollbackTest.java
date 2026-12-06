import java.io.IOException;
import java.time.LocalDateTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

import model.Student;
import model.Cafeteria;
import model.FoodItem;

import service.FoodService;
import service.NotificationService;
import service.ReservationService;

public class ReservationRollbackTest {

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
            System.out.println("Use R1 or R2.");
            System.exit(1);
        }

        String test = args[0];

        if (!test.equals("R1") && !test.equals("R2")) {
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

        Path foodPath = Path.of("data", "foods.txt");

        Path reservationPath = Path.of("data", "reservations.txt");

        Path notificationPath = Path.of("data", "notifications.txt");

        String originalFoods = Files.readString(foodPath);

        String originalReservations = Files.readString(reservationPath);

        String originalNotifications = Files.readString(notificationPath);

        System.out.println("\n=== TEST " + test + " ===");

        check(
                foodService.findById(foodId)
                        .getAvailableQuantity() == 10,
                "Initial stock is 10");

        if (test.equals("R1")) {

            System.out.println("Lock data/foods.txt");

        } else {

            System.out.println("Lock data/reservations.txt");
        }

        System.out.println(
                "Press ENTER after locking the file.");

        input.nextLine();

        try {

            reservationService.reserve(student, foodId, 3);

            check(false, "IOException expected");

        } catch (IOException e) {

            check(true, "IOException caught");

            System.out.println(
                    "Expected error: " + e.getMessage());
        }

        check(
                foodService.findById(foodId)
                        .getAvailableQuantity() == 10,
                "Stock remains or returns to 10");

        check(
                reservationService.listFor(student).length == 0,
                "No reservation stored in memory");

        check(
                notificationService.listFor(student).length == 0,
                "No student notification");

        check(
                notificationService.listFor(cafe).length == 0,
                "No cafeteria notification");

        System.out.println(
                "\nUnlock the file and press ENTER again.");

        // Consume any remaining characters from the first line.
        // Wait for the next line of input.
        input.nextLine();

        // File verification after unlocking
        check(
                Files.readString(foodPath).equals(originalFoods),
                "Food file unchanged");

        check(
                Files.readString(reservationPath)
                        .equals(originalReservations),
                "Reservation file unchanged");

        check(
                Files.readString(notificationPath)
                        .equals(originalNotifications),
                "Notification file unchanged");

        FoodService reloadedFoodService = new FoodService();

        check(
                reloadedFoodService.findById(foodId)
                        .getAvailableQuantity() == 10,
                "Reloaded stock is 10");

        System.out.println("\n=== TEST SUMMARY ===");

        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }
}