
import java.time.LocalDate;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import model.*;
import service.*;

public class WastePermissionTest {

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

    private static WasteRecord createRecord(
            String cafeteriaId, double weight) {

        return new WasteRecord(
                "TEMP",
                cafeteriaId,
                LocalDate.now(),
                "Rice",
                5,
                weight,
                "Unsold food");
    }

    private static void checkDenied(
            ImpactService service,
            User actor,
            Admin admin,
            String action,
            String label) throws Exception {

        int countBefore = service.listWaste(admin).length;

        Path file = Path.of("data/waste_records.txt");

        byte[] before = Files.readAllBytes(file);

        try {

            switch (action) {

                case "WRITE":
                    service.recordWaste(
                            actor,
                            createRecord("C001", 10.0));
                    break;

                case "READ":
                    service.listWaste(actor);
                    break;

                case "IMPACT":
                    service.calculateImpact(actor);
                    break;

                default:
                    throw new IllegalArgumentException(
                            "Unknown test action");
            }

            check(false, label + " rejected");

        } catch (SecurityException e) {

            check(true, label + " rejected");

            System.out.println(
                    "  Exception: " + e.getMessage());
        }

        check(
                service.listWaste(admin).length == countBefore,
                label + " - Memory unchanged");

        check(
                Arrays.equals(
                        before,
                        Files.readAllBytes(file)),
                label + " - File unchanged");
    }

    public static void main(String[] args)
            throws Exception {

        Path workingDirectory = Path.of("").toAbsolutePath().normalize();

        if (!workingDirectory.getFileName()
                .toString().startsWith("permission-test-")) {

            throw new IllegalStateException(
                    "Run inside an isolated permission-test directory.");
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

        Student student = new Student(
                "S001", "Student",
                "student@example.com",
                "dummy", true, "MAT001");

        Student inactiveStudent = new Student(
                "S002", "Inactive Student",
                "inactiveStudent@example.com",
                "dummy", false, "MAT002");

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

        Cafeteria inactiveCafe = new Cafeteria(
                "C004", "Inactive Owner",
                "inactiveCafe@example.com",
                "dummy", false, "Inactive Cafe", "UM");

        Admin admin = new Admin(
                "A001", "Admin",
                "admin@example.com",
                "dummy", true);

        Admin inactiveAdmin = new Admin(
                "A002", "Inactive Admin",
                "inactiveAdmin@example.com",
                "dummy", false);

        System.out.println(
                "\n=== TEST 1: CAFETERIA OWNERSHIP ===");

        WasteRecord recordA = impactService.recordWaste(
                cafeA,
                createRecord("C002", 2.5));

        WasteRecord recordB = impactService.recordWaste(
                cafeB,
                createRecord("C001", 4.0));

        WasteRecord recordC = impactService.recordWaste(
                cafeA,
                createRecord("C003", 1.5));

        check(
                recordA.getCafeteriaId().equals("C001"),
                "Cafe A cannot assign record to Cafe B");

        check(
                recordB.getCafeteriaId().equals("C002"),
                "Cafe B cannot assign record to Cafe A");

        check(
                recordC.getCafeteriaId().equals("C001"),
                "Ownership always derived from actor");

        System.out.println(
                "\n=== TEST 2: DATA ISOLATION ===");

        WasteRecord[] recordsA = impactService.listWaste(cafeA);

        WasteRecord[] recordsB = impactService.listWaste(cafeB);

        check(recordsA.length == 2,
                "Cafe A sees two records");

        check(recordsB.length == 1,
                "Cafe B sees one record");

        boolean allOwnedByA = true;

        for (WasteRecord record : recordsA) {

            if (!record.getCafeteriaId().equals("C001")) {
                allOwnedByA = false;
            }
        }

        check(allOwnedByA,
                "Cafe A sees only its own records");

        boolean allOwnedByB = true;

        for (WasteRecord record : recordsB) {

            if (!record.getCafeteriaId().equals("C002")) {
                allOwnedByB = false;
            }
        }

        check(allOwnedByB,
                "Cafe B sees only its own records");

        check(
                impactService.listWaste(cafeC).length == 0,
                "Cafe C cannot see other cafes' records");

        check(
                impactService.listWaste(admin).length == 3,
                "Admin sees all three records");

        System.out.println(
                "\n=== TEST 3: IMPACT ISOLATION ===");

        check(
                impactService.calculateImpact(cafeA)
                        .getRecordedWasteKg() == 4.0,
                "Cafe A waste total is 4.0 kg");

        check(
                impactService.calculateImpact(cafeB)
                        .getRecordedWasteKg() == 4.0,
                "Cafe B waste total is 4.0 kg");

        check(
                impactService.calculateImpact(cafeC)
                        .getRecordedWasteKg() == 0.0,
                "Cafe C waste total is zero");

        check(
                impactService.calculateImpact(admin)
                        .getRecordedWasteKg() == 8.0,
                "Admin waste total is 8.0 kg");

        check(
                impactService.calculateImpact(student)
                        .getRecordedWasteKg() == 0.0,
                "Student cannot access cafeteria waste totals");

        System.out.println(
                "\n=== TEST 4: STUDENT PERMISSIONS ===");

        checkDenied(
                impactService, student, admin,
                "WRITE", "Student waste submission");

        checkDenied(
                impactService, student, admin,
                "READ", "Student waste history");

        System.out.println(
                "\n=== TEST 5: ADMIN PERMISSIONS ===");

        checkDenied(
                impactService, admin, admin,
                "WRITE", "Admin waste submission");

        System.out.println(
                "\n=== TEST 6: INACTIVE ACCOUNTS ===");

        User[] inactiveUsers = {
                inactiveStudent,
                inactiveCafe,
                inactiveAdmin
        };

        for (User user : inactiveUsers) {

            checkDenied(
                    impactService, user, admin,
                    "WRITE", user.getRole() + " inactive write");

            checkDenied(
                    impactService, user, admin,
                    "READ", user.getRole() + " inactive read");

            checkDenied(
                    impactService, user, admin,
                    "IMPACT", user.getRole() + " inactive impact");
        }

        System.out.println(
                "\n=== TEST 7: NULL ACTOR ===");

        checkDenied(
                impactService, null, admin,
                "WRITE", "Null actor write");

        checkDenied(
                impactService, null, admin,
                "READ", "Null actor read");

        checkDenied(
                impactService, null, admin,
                "IMPACT", "Null actor impact");

        System.out.println(
                "\n=== TEST 8: FINAL CONSISTENCY ===");

        check(
                impactService.listWaste(admin).length == 3,
                "Only three valid records remain");

        check(
                Files.readAllLines(
                        Path.of("data/waste_records.txt"))
                        .size() == 3,
                "File contains only three valid records");

        check(
                impactService.calculateImpact(admin)
                        .getRecordedWasteKg() == 8.0,
                "Total waste remains unchanged");

        System.out.println("\n=== TEST SUMMARY ===");

        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }
}
