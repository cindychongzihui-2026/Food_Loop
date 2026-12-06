
import java.time.LocalDate;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import model.*;
import service.*;

import exception.AIServiceException;

public class AIServiceTest {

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

    private static void checkDenied(
            AIService service,
            User actor,
            String label) throws Exception {

        try {

            service.advise(actor);

            check(false, label + " rejected");

        } catch (SecurityException e) {

            check(true, label + " rejected");

            System.out.println(
                    "  Exception: " + e.getMessage());
        }
    }

    private static WasteRecord createWaste(
            int quantity, double weight) {

        return new WasteRecord(
                "TEMP",
                "TEMP-CAFE",
                LocalDate.now(),
                "Rice",
                quantity,
                weight,
                "Unsold food");
    }

    public static void main(String[] args)
            throws Exception {

        Path workingDirectory = Path.of("").toAbsolutePath().normalize();

        if (!workingDirectory.getFileName()
                .toString().startsWith("ai-test-")) {

            throw new IllegalStateException(
                    "Run inside an isolated ai-test directory.");
        }

        if (Files.exists(Path.of("data"))) {

            throw new IllegalStateException(
                    "Test requires a fresh data directory.");
        }

        String apiKey = System.getenv("FOODLOOP_AI_API_KEY");

        if (apiKey != null && !apiKey.isBlank()) {

            throw new IllegalStateException(
                    "Offline test requires no configured API key.");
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

        AIService aiService = new AIService(impactService);

        Cafeteria cafeA = new Cafeteria(
                "C001", "Owner A",
                "cafeA@example.com",
                "dummy", true, "Cafe A", "UM");

        Cafeteria cafeB = new Cafeteria(
                "C002", "Owner B",
                "cafeB@example.com",
                "dummy", true, "Cafe B", "UM");

        Cafeteria inactiveCafe = new Cafeteria(
                "C003", "Inactive Owner",
                "inactiveCafe@example.com",
                "dummy", false, "Inactive Cafe", "UM");

        Student student = new Student(
                "S001", "Student",
                "student@example.com",
                "dummy", true, "MAT001");

        Student inactiveStudent = new Student(
                "S002", "Inactive Student",
                "inactiveStudent@example.com",
                "dummy", false, "MAT002");

        Admin admin = new Admin(
                "A001", "Admin",
                "admin@example.com",
                "dummy", true);

        Admin inactiveAdmin = new Admin(
                "A002", "Inactive Admin",
                "inactiveAdmin@example.com",
                "dummy", false);

        System.out.println(
                "\n=== TEST 1: EMPTY WASTE RECORDS ===");

        String emptyAdvice = aiService.advise(cafeA);

        System.out.println(emptyAdvice);

        check(
                emptyAdvice != null
                        && !emptyAdvice.isBlank(),
                "Empty data returns a friendly message");

        check(
                emptyAdvice.equals(
                        "No waste records yet. Add a waste record before requesting recommendations."),
                "Correct empty-data message");

        check(
                impactService.listWaste(cafeA).length == 0,
                "AI does not create waste records");

        System.out.println(
                "\n=== TEST 2: ACCESS CONTROL ===");

        checkDenied(
                aiService, student,
                "Student AI access");

        checkDenied(
                aiService, admin,
                "Admin AI access");

        checkDenied(
                aiService, inactiveCafe,
                "Inactive cafeteria AI access");

        checkDenied(
                aiService, inactiveStudent,
                "Inactive student AI access");

        checkDenied(
                aiService, inactiveAdmin,
                "Inactive admin AI access");

        checkDenied(
                aiService, null,
                "Null actor AI access");

        System.out.println(
                "\n=== TEST 3: PREPARE WASTE DATA ===");

        impactService.recordWaste(
                cafeA, createWaste(5, 2.5));

        impactService.recordWaste(
                cafeA, createWaste(3, 1.5));

        check(
                impactService.listWaste(cafeA).length == 2,
                "Cafe A has two waste records");

        check(
                impactService.calculateImpact(cafeA)
                        .getRecordedWasteKg() == 4.0,
                "Cafe A total waste is 4.0 kg");

        check(
                impactService.listWaste(cafeB).length == 0,
                "Cafe B has no waste records");

        Path wasteFile = Path.of("data/waste_records.txt");

        byte[] wasteBefore = Files.readAllBytes(wasteFile);

        System.out.println(
                "\n=== TEST 4: MISSING API KEY ===");

        try {

            aiService.advise(cafeA);

            check(false, "Missing API key rejected");

        } catch (AIServiceException e) {

            check(true, "Missing API key rejected");

            check(
                    e.getMessage().equals(
                            "AI API key is not configured."),
                    "Correct missing-key error message");

            System.out.println(
                    "  Exception: " + e.getMessage());
        }

        System.out.println(
                "\n=== TEST 5: CAFETERIA DATA ISOLATION ===");

        String cafeBAdvice = aiService.advise(cafeB);

        check(
                cafeBAdvice.equals(emptyAdvice),
                "Cafe B does not use Cafe A waste records");

        check(
                impactService.listWaste(cafeB).length == 0,
                "Cafe B still has no records");

        System.out.println(
                "\n=== TEST 6: READ-ONLY CONSISTENCY ===");

        check(
                Arrays.equals(
                        wasteBefore,
                        Files.readAllBytes(wasteFile)),
                "AI requests do not modify waste file");

        check(
                impactService.listWaste(admin).length == 2,
                "System waste record count unchanged");

        check(
                impactService.listWaste(cafeA).length == 2,
                "Cafe A record count unchanged");

        check(
                impactService.calculateImpact(admin)
                        .getRecordedWasteKg() == 4.0,
                "System waste total unchanged");

        check(
                reservationService.listCollected().length == 0,
                "AI does not create collected reservations");

        System.out.println("\n=== TEST SUMMARY ===");

        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }
}
