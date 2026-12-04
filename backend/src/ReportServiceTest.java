
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import model.*;
import service.*;

public class ReportServiceTest {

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

    private static void checkReport(
            ReportService service,
            User actor,
            long expectedMeals,
            String expectedMoney,
            double expectedWaste,
            String label) {

        String report = service.generate(actor);

        System.out.println("\n" + label + ":");
        System.out.println(report);

        String[] lines = report.strip().split("\\R");

        check(
                lines.length == 5,
                label + " - Correct report structure");

        check(
                report.startsWith(
                        "FoodLoop Sustainability Report\n"),
                label + " - Correct report title");

        check(
                report.contains(
                        "Generated on: " + LocalDate.now() + "\n"),
                label + " - Correct generated date");

        check(
                report.contains(
                        "Meals rescued: " + expectedMeals + "\n"),
                label + " - Correct meals rescued");

        check(
                report.contains(
                        "Money saved: RM " + expectedMoney + "\n"),
                label + " - Correct money saved");

        check(
                report.contains(
                        "Recorded food waste: "
                                + expectedWaste + " kg\n"),
                label + " - Correct recorded waste");
    }

    private static void checkDenied(
            ReportService service,
            User actor,
            String label) {

        try {

            service.generate(actor);

            check(false, label + " rejected");

        } catch (SecurityException e) {

            check(true, label + " rejected");

            System.out.println(
                    "  Exception: " + e.getMessage());
        }
    }

    private static String reservationLine(
            String id,
            String studentId,
            String cafeId,
            int quantity,
            long originalPrice,
            long reservedPrice,
            String status) {

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime deadline = status.equals("EXPIRED")
                ? now.minusHours(1)
                : now.plusHours(3);

        String collectedAt = status.equals("COLLECTED")
                ? now.minusHours(2).toString()
                : "";

        return String.join("|",
                id,
                studentId,
                "FOOD-" + id,
                cafeId,
                Integer.toString(quantity),
                Long.toString(originalPrice),
                Long.toString(reservedPrice),
                now.minusHours(3).toString(),
                deadline.toString(),
                collectedAt,
                status);
    }

    private static WasteRecord createWaste(
            double weight) {

        return new WasteRecord(
                "TEMP",
                "TEMP-CAFE",
                LocalDate.now(),
                "Rice",
                5,
                weight,
                "Unsold food");
    }

    public static void main(String[] args)
            throws Exception {

        Path workingDirectory = Path.of("").toAbsolutePath().normalize();

        if (!workingDirectory.getFileName()
                .toString().startsWith("report-test-")) {

            throw new IllegalStateException(
                    "Run inside an isolated report-test directory.");
        }

        if (Files.exists(Path.of("data"))) {

            throw new IllegalStateException(
                    "Test requires a fresh data directory.");
        }

        Files.createDirectories(Path.of("data"));

        FoodService foodService = new FoodService();

        NotificationService notificationService = new NotificationService();

        notificationService.load();

        ReservationService reservationService = new ReservationService(
                foodService,
                notificationService);

        reservationService.load();

        ImpactService impactService = new ImpactService(reservationService);

        impactService.load();

        ReportService reportService = new ReportService(impactService);

        Cafeteria cafeA = new Cafeteria(
                "C001", "Owner A",
                "cafeA@example.com",
                "dummy", true, "Cafe A", "UM");

        Cafeteria cafeB = new Cafeteria(
                "C002", "Owner B",
                "cafeB@example.com",
                "dummy", true, "Cafe B", "UM");

        Cafeteria cafeC = new Cafeteria(
                "C003", "Owner C",
                "cafeC@example.com",
                "dummy", true, "Cafe C", "UM");

        Admin admin = new Admin(
                "A001", "Admin",
                "admin@example.com",
                "dummy", true);

        Student student = new Student(
                "S001", "Student",
                "student@example.com",
                "dummy", true, "MAT001");

        Cafeteria inactiveCafe = new Cafeteria(
                "C004", "Inactive Owner",
                "inactiveCafe@example.com",
                "dummy", false, "Inactive Cafe", "UM");

        Admin inactiveAdmin = new Admin(
                "A002", "Inactive Admin",
                "inactiveAdmin@example.com",
                "dummy", false);

        System.out.println(
                "\n=== TEST 1: EMPTY REPORTS ===");

        checkReport(
                reportService, cafeA,
                0, "0.00", 0.0,
                "Empty cafeteria report");

        checkReport(
                reportService, admin,
                0, "0.00", 0.0,
                "Empty admin report");

        System.out.println(
                "\n=== TEST 2: PREPARE DATA ===");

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

        Path reservationFile = Path.of("data/reservations.txt");

        Path wasteFile = Path.of("data/waste_records.txt");

        Files.writeString(
                reservationFile,
                String.join("\n", reservations) + "\n",
                StandardCharsets.UTF_8);

        reservationService.load();

        impactService.recordWaste(
                cafeA, createWaste(2.5));

        impactService.recordWaste(
                cafeB, createWaste(4.0));

        byte[] reservationsBefore = Files.readAllBytes(reservationFile);

        byte[] wasteBefore = Files.readAllBytes(wasteFile);

        System.out.println(
                "\n=== TEST 3: REPORT ACCURACY ===");

        checkReport(
                reportService, cafeA,
                2, "8.00", 2.5,
                "Cafeteria A report");

        checkReport(
                reportService, cafeB,
                3, "12.00", 4.0,
                "Cafeteria B report");

        checkReport(
                reportService, cafeC,
                0, "0.00", 0.0,
                "Cafeteria without records");

        checkReport(
                reportService, admin,
                5, "20.00", 6.5,
                "Admin system-wide report");

        System.out.println(
                "\n=== TEST 4: ACCESS CONTROL ===");

        checkDenied(
                reportService, student,
                "Student report generation");

        checkDenied(
                reportService, inactiveCafe,
                "Inactive cafeteria report generation");

        checkDenied(
                reportService, inactiveAdmin,
                "Inactive admin report generation");

        checkDenied(
                reportService, null,
                "Null actor report generation");

        System.out.println(
                "\n=== TEST 5: READ-ONLY CONSISTENCY ===");

        check(
                Arrays.equals(
                        reservationsBefore,
                        Files.readAllBytes(reservationFile)),
                "Report generation does not modify reservations");

        check(
                Arrays.equals(
                        wasteBefore,
                        Files.readAllBytes(wasteFile)),
                "Report generation does not modify waste file");

        check(
                impactService.listWaste(admin).length == 2,
                "Waste record count unchanged");

        check(
                reservationService.listCollected().length == 2,
                "Collected reservation count unchanged");

        System.out.println(
                "\n=== TEST 6: CURRENCY PRECISION ===");

        String extraReservation = reservationLine(
                "R006", "S001", "C001",
                1, 999, 666, "COLLECTED");

        Files.writeString(
                reservationFile,
                String.join("\n", reservations)
                        + "\n" + extraReservation + "\n",
                StandardCharsets.UTF_8);

        reservationService.load();

        checkReport(
                reportService, cafeA,
                3, "11.33", 2.5,
                "Cafeteria A precise currency");

        checkReport(
                reportService, admin,
                6, "23.33", 6.5,
                "Admin precise currency");

        System.out.println(
                "\n=== TEST 7: RELOAD CONSISTENCY ===");

        ReservationService reloadedReservations = new ReservationService(
                foodService,
                notificationService);

        reloadedReservations.load();

        ImpactService reloadedImpact = new ImpactService(reloadedReservations);

        reloadedImpact.load();

        ReportService reloadedReport = new ReportService(reloadedImpact);

        check(
                reportService.generate(cafeA)
                        .equals(reloadedReport.generate(cafeA)),
                "Cafe report unchanged after reload");

        check(
                reportService.generate(admin)
                        .equals(reloadedReport.generate(admin)),
                "Admin report unchanged after reload");

        System.out.println("\n=== TEST SUMMARY ===");

        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }
}
