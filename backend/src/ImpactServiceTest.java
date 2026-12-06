
import java.time.LocalDateTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

import model.Student;
import model.Cafeteria;
import model.Admin;
import model.User;
import model.ImpactSummary;

import service.FoodService;
import service.NotificationService;
import service.ReservationService;
import service.ImpactService;

public class ImpactServiceTest {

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

    private static void checkImpact(
            ImpactService service,
            User actor,
            long expectedMeals,
            long expectedMoney,
            String label) {

        ImpactSummary summary =
                service.calculateImpact(actor);

        check(
                summary.getMealsRescued() == expectedMeals,
                label + " - Meals rescued"
                + " | Expected: " + expectedMeals
                + " | Actual: " + summary.getMealsRescued());

        check(
                summary.getMoneySavedCents() == expectedMoney,
                label + " - Money saved"
                + " | Expected: " + expectedMoney
                + " | Actual: " + summary.getMoneySavedCents());

        check(
                summary.getRecordedWasteKg() == 0.0,
                label + " - No recorded waste");
    }

    private static String reservationLine(
            String reservationId,
            String studentId,
            String cafeteriaId,
            int quantity,
            long originalPrice,
            long reservedPrice,
            String status) {

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime reservedAt = now.minusHours(3);

        LocalDateTime deadline =
                status.equals("EXPIRED")
                ? now.minusHours(1)
                : now.plusHours(3);

        String collectedAt =
                status.equals("COLLECTED")
                ? now.minusHours(2).toString()
                : "";

        return String.join("|",
                reservationId,
                studentId,
                "FOOD-" + reservationId,
                cafeteriaId,
                Integer.toString(quantity),
                Long.toString(originalPrice),
                Long.toString(reservedPrice),
                reservedAt.toString(),
                deadline.toString(),
                collectedAt,
                status);
    }

    public static void main(String[] args)
            throws Exception {

        // Prevent accidental execution in the real backend.
        Path workingDirectory =
                Path.of("").toAbsolutePath().normalize();

        if (!workingDirectory.getFileName()
                .toString().startsWith("impact-test-")) {

            throw new IllegalStateException(
                    "Run this test inside an isolated impact-test directory.");
        }

        Path dataDirectory = Path.of("data");

        if (Files.exists(dataDirectory)) {
            throw new IllegalStateException(
                    "Test requires a fresh data directory.");
        }

        Files.createDirectories(dataDirectory);

        Student studentA = new Student(
                "S001", "Student A",
                "studentA@example.com",
                "dummy", true, "MAT001");

        Student studentB = new Student(
                "S002", "Student B",
                "studentB@example.com",
                "dummy", true, "MAT002");

        Student studentC = new Student(
                "S003", "Student C",
                "studentC@example.com",
                "dummy", true, "MAT003");

        Student inactiveStudent = new Student(
                "S004", "Inactive Student",
                "inactive@example.com",
                "dummy", false, "MAT004");

        Cafeteria cafeA = new Cafeteria(
                "C001", "Cafe Owner A",
                "cafeA@example.com",
                "dummy", true,
                "Cafe A", "UM");

        Cafeteria cafeB = new Cafeteria(
                "C002", "Cafe Owner B",
                "cafeB@example.com",
                "dummy", true,
                "Cafe B", "UM");

        Admin admin = new Admin(
                "A001", "Test Admin",
                "admin@example.com",
                "dummy", true);

        FoodService foodService = new FoodService();

        NotificationService notificationService =
                new NotificationService();

        notificationService.load();

        ReservationService reservationService =
                new ReservationService(
                        foodService,
                        notificationService);

        reservationService.load();

        ImpactService impactService =
                new ImpactService(reservationService);

        impactService.load();

        System.out.println("\n=== TEST 1: EMPTY DATA ===");

        checkImpact(
                impactService, studentA,
                0, 0, "Empty student");

        checkImpact(
                impactService, admin,
                0, 0, "Empty system");

        System.out.println(
                "\n=== TEST 2: MIXED RESERVATION STATUS ===");

        String[] reservations = {

            reservationLine(
                    "R001", "S001", "C001",
                    2, 800, 400, "COLLECTED"),

            reservationLine(
                    "R002", "S001", "C001",
                    3, 1000, 500, "RESERVED"),

            reservationLine(
                    "R003", "S001", "C002",
                    1, 600, 300, "CANCELLED"),

            reservationLine(
                    "R004", "S002", "C001",
                    2, 700, 300, "EXPIRED"),

            reservationLine(
                    "R005", "S002", "C002",
                    3, 600, 200, "COLLECTED")
        };

        Files.writeString(
                Path.of("data/reservations.txt"),
                String.join("\n", reservations) + "\n",
                StandardCharsets.UTF_8);

        reservationService.load();

        check(
                reservationService.listCollected().length == 2,
                "Only two reservations are collected");

        checkImpact(
                impactService, studentA,
                2, 800, "Student A");

        checkImpact(
                impactService, studentB,
                3, 1200, "Student B");

        checkImpact(
                impactService, studentC,
                0, 0, "Student without reservations");

        checkImpact(
                impactService, cafeA,
                2, 800, "Cafeteria A");

        checkImpact(
                impactService, cafeB,
                3, 1200, "Cafeteria B");

        checkImpact(
                impactService, admin,
                5, 2000, "Admin system-wide impact");

        System.out.println(
                "\n=== TEST 3: FREE FOOD AND NO DISCOUNT ===");

        String freeFood = reservationLine(
                "R006", "S001", "C001",
                2, 500, 0, "COLLECTED");

        String noDiscount = reservationLine(
                "R007", "S002", "C002",
                1, 700, 700, "COLLECTED");

        Files.writeString(
                Path.of("data/reservations.txt"),
                String.join("\n", reservations)
                + "\n" + freeFood
                + "\n" + noDiscount + "\n",
                StandardCharsets.UTF_8);

        reservationService.load();

        check(
                reservationService.listCollected().length == 4,
                "Four collected reservations");

        checkImpact(
                impactService, studentA,
                4, 1800, "Free food savings");

        checkImpact(
                impactService, studentB,
                4, 1200, "No discount savings");

        checkImpact(
                impactService, cafeA,
                4, 1800, "Updated Cafeteria A");

        checkImpact(
                impactService, cafeB,
                4, 1200, "Updated Cafeteria B");

        checkImpact(
                impactService, admin,
                8, 3000, "Updated system-wide impact");

        System.out.println(
                "\n=== TEST 4: ACCESS CONTROL ===");

        try {
            impactService.calculateImpact(inactiveStudent);

            check(false, "Inactive account rejected");

        } catch (SecurityException e) {

            check(true, "Inactive account rejected");
        }

        try {
            impactService.calculateImpact(null);

            check(false, "Null account rejected");

        } catch (SecurityException e) {

            check(true, "Null account rejected");
        }

        System.out.println(
                "\n=== TEST 5: RELOAD CONSISTENCY ===");

        ReservationService reloadedReservations =
                new ReservationService(
                        foodService,
                        notificationService);

        reloadedReservations.load();

        ImpactService reloadedImpact =
                new ImpactService(reloadedReservations);

        reloadedImpact.load();

        checkImpact(
                reloadedImpact, studentA,
                4, 1800, "Reloaded Student A");

        checkImpact(
                reloadedImpact, studentB,
                4, 1200, "Reloaded Student B");

        checkImpact(
                reloadedImpact, admin,
                8, 3000, "Reloaded Admin");

        System.out.println("\n=== TEST SUMMARY ===");

        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }
}
