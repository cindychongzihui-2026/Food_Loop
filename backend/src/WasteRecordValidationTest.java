
import java.time.LocalDate;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import model.Cafeteria;
import model.WasteRecord;

import service.FoodService;
import service.NotificationService;
import service.ReservationService;
import service.ImpactService;

import exception.InvalidWasteRecordException;

public class WasteRecordValidationTest {

    private static int passed = 0;
    private static int failed = 0;

    private static final Path WASTE_FILE = Path.of("data/waste_records.txt");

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
            LocalDate date,
            String category,
            int quantity,
            double weight,
            String reason) {

        return new WasteRecord(
                "TEMP-ID",
                "TEMP-CAFE",
                date,
                category,
                quantity,
                weight,
                reason);
    }

    private static void checkInvalid(
            ImpactService service,
            Cafeteria cafe,
            WasteRecord record,
            String label) throws Exception {

        int countBefore = service.listWaste(cafe).length;

        byte[] fileBefore = Files.readAllBytes(WASTE_FILE);

        try {

            service.recordWaste(cafe, record);

            check(false, label + " rejected");

        } catch (InvalidWasteRecordException e) {

            check(true, label + " rejected");

            System.out.println(
                    "  Exception: " + e.getMessage());
        }

        check(
                service.listWaste(cafe).length == countBefore,
                label + " - Memory unchanged");

        check(
                Arrays.equals(
                        fileBefore,
                        Files.readAllBytes(WASTE_FILE)),
                label + " - File unchanged");
    }

    public static void main(String[] args)
            throws Exception {

        Path workingDirectory = Path.of("").toAbsolutePath().normalize();

        if (!workingDirectory.getFileName()
                .toString().startsWith("waste-test-")) {

            throw new IllegalStateException(
                    "Run inside an isolated waste-test directory.");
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

        Cafeteria cafe = new Cafeteria(
                "C001",
                "Test Cafe Owner",
                "cafe@example.com",
                "dummy",
                true,
                "Test Cafe",
                "UM");

        LocalDate today = LocalDate.now();

        System.out.println(
                "\n=== TEST 1: VALID WASTE RECORD ===");

        WasteRecord validRecord = createRecord(
                today,
                "Rice",
                5,
                2.5,
                "Unsold food");

        WasteRecord savedRecord = impactService.recordWaste(
                cafe, validRecord);

        check(
                savedRecord != null,
                "Valid record accepted");

        check(
                savedRecord.getRecordId().startsWith("W-"),
                "Generated waste record ID");

        check(
                !savedRecord.getRecordId().equals("TEMP-ID"),
                "Client-provided record ID ignored");

        check(
                savedRecord.getCafeteriaId().equals("C001"),
                "Correct cafeteria ownership");

        check(
                savedRecord.getDate().equals(today),
                "Correct date");

        check(
                savedRecord.getFoodCategory().equals("Rice"),
                "Correct food category");

        check(
                savedRecord.getLeftoverQuantity() == 5,
                "Correct leftover quantity");

        check(
                savedRecord.getWasteKg() == 2.5,
                "Correct waste weight");

        check(
                savedRecord.getReason().equals("Unsold food"),
                "Correct waste reason");

        check(
                impactService.listWaste(cafe).length == 1,
                "Record stored in array");

        check(
                Files.exists(WASTE_FILE),
                "Waste file created");

        check(
                Files.readAllLines(WASTE_FILE).size() == 1,
                "One record saved to file");

        System.out.println(
                "\n=== TEST 2: ZERO VALUES ===");

        WasteRecord zeroRecord = createRecord(
                today,
                "Noodles",
                0,
                0.0,
                "No leftovers");

        WasteRecord savedZero = impactService.recordWaste(
                cafe, zeroRecord);

        check(
                savedZero.getLeftoverQuantity() == 0,
                "Zero quantity accepted");

        check(
                savedZero.getWasteKg() == 0.0,
                "Zero weight accepted");

        check(
                impactService.listWaste(cafe).length == 2,
                "Two records stored");

        check(
                !savedRecord.getRecordId()
                        .equals(savedZero.getRecordId()),
                "Unique generated record IDs");

        System.out.println(
                "\n=== TEST 3: INVALID NUMBERS ===");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        -1, 2.5, "Unsold food"),
                "Negative quantity");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        5, -1.0, "Unsold food"),
                "Negative weight");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        5, Double.NaN, "Unsold food"),
                "NaN weight");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        5, Double.POSITIVE_INFINITY,
                        "Unsold food"),
                "Positive infinity");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        5, Double.NEGATIVE_INFINITY,
                        "Unsold food"),
                "Negative infinity");

        System.out.println(
                "\n=== TEST 4: INVALID DATES ===");

        checkInvalid(
                impactService, cafe,
                createRecord(today.plusDays(1), "Rice",
                        5, 2.5, "Unsold food"),
                "Future date");

        checkInvalid(
                impactService, cafe,
                createRecord(null, "Rice",
                        5, 2.5, "Unsold food"),
                "Null date");

        System.out.println(
                "\n=== TEST 5: INVALID TEXT ===");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "",
                        5, 2.5, "Unsold food"),
                "Empty category");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "   ",
                        5, 2.5, "Unsold food"),
                "Blank category");

        checkInvalid(
                impactService, cafe,
                createRecord(today, null,
                        5, 2.5, "Unsold food"),
                "Null category");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        5, 2.5, ""),
                "Empty reason");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        5, 2.5, "   "),
                "Blank reason");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        5, 2.5, null),
                "Null reason");

        System.out.println(
                "\n=== TEST 6: FILE FORMAT PROTECTION ===");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice|Noodles",
                        5, 2.5, "Unsold food"),
                "Pipe in category");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        5, 2.5, "Unsold|food"),
                "Pipe in reason");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice\nNoodles",
                        5, 2.5, "Unsold food"),
                "Newline in category");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        5, 2.5, "Unsold\nfood"),
                "Newline in reason");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice\rNoodles",
                        5, 2.5, "Unsold food"),
                "Carriage return in category");

        checkInvalid(
                impactService, cafe,
                createRecord(today, "Rice",
                        5, 2.5, "Unsold\rfood"),
                "Carriage return in reason");

        System.out.println(
                "\n=== TEST 7: NULL RECORD ===");

        checkInvalid(
                impactService, cafe,
                null,
                "Null waste record");

        System.out.println(
                "\n=== TEST 8: FINAL CONSISTENCY ===");

        check(
                impactService.listWaste(cafe).length == 2,
                "Only two valid records in memory");

        check(
                Files.readAllLines(WASTE_FILE).size() == 2,
                "Only two valid records in file");

        check(
                impactService.calculateImpact(cafe)
                        .getRecordedWasteKg() == 2.5,
                "Correct total recorded waste");

        System.out.println("\n=== TEST SUMMARY ===");

        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }
}
