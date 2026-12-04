
import java.time.LocalDate;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import model.*;
import service.*;
import exception.AIServiceException;

public class AILiveTest {

    public static void main(String[] args)
            throws Exception {

        Path directory = Path.of("")
                .toAbsolutePath().normalize();

        if (!directory.getFileName().toString()
                .startsWith("ai-live-test-")) {

            throw new IllegalStateException(
                    "Use an isolated AI live test directory.");
        }

        if (Files.exists(Path.of("data"))) {

            throw new IllegalStateException(
                    "Use a fresh test directory.");
        }

        String key = System.getenv("FOODLOOP_AI_API_KEY");

        if (key == null || key.isBlank()) {

            System.out.println(
                    "API key is not configured.");

            System.exit(1);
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

        Cafeteria cafe = new Cafeteria(
                "C001",
                "Test Owner",
                "cafe@example.com",
                "dummy",
                true,
                "Test Cafeteria",
                "UM");

        impactService.recordWaste(
                cafe,
                new WasteRecord(
                        "TEMP1",
                        "C001",
                        LocalDate.now(),
                        "Rice",
                        10,
                        3.5,
                        "Unsold food"));

        impactService.recordWaste(
                cafe,
                new WasteRecord(
                        "TEMP2",
                        "C001",
                        LocalDate.now(),
                        "Noodles",
                        8,
                        2.5,
                        "Unsold food"));

        impactService.recordWaste(
                cafe,
                new WasteRecord(
                        "TEMP3",
                        "C001",
                        LocalDate.now(),
                        "Bakery",
                        6,
                        1.0,
                        "Unsold food"));

        Path wasteFile = Path.of("data/waste_records.txt");

        byte[] before = Files.readAllBytes(wasteFile);

        System.out.println(
                "\n=== LIVE GEMINI TEST ===");

        System.out.println("Waste records: 3");
        System.out.println("Leftover portions: 24");
        System.out.println("Recorded waste: 7.0 kg");

        System.out.println(
                "\nSending request to Gemini...");

        long start = System.currentTimeMillis();

        try {

            String advice = aiService.advise(cafe);

            long duration = System.currentTimeMillis() - start;

            System.out.println(
                    "\n=== GEMINI RESPONSE ===");

            System.out.println(advice);

            System.out.println(
                    "\nResponse time: " + duration + " ms");

            boolean validAdvice = advice != null && !advice.isBlank();

            boolean unchangedFile = Arrays.equals(
                    before,
                    Files.readAllBytes(wasteFile));

            boolean unchangedRecords = impactService.listWaste(cafe).length == 3;

            System.out.println(
                    "\n=== TEST SUMMARY ===");

            System.out.println(
                    (validAdvice ? "PASS" : "FAIL")
                            + ": Non-empty AI advice received");

            System.out.println(
                    (unchangedFile ? "PASS" : "FAIL")
                            + ": Waste file unchanged");

            System.out.println(
                    (unchangedRecords ? "PASS" : "FAIL")
                            + ": Waste record count unchanged");

            if (!validAdvice
                    || !unchangedFile
                    || !unchangedRecords) {

                System.exit(1);
            }

        } catch (AIServiceException e) {

            System.out.println(
                    "AIServiceException: " + e.getMessage());

            System.exit(1);
        }
    }
}
