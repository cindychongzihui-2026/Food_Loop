
import java.time.LocalDate;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.Arrays;

import model.*;
import service.*;

import exception.InvalidWasteRecordException;
import exception.StorageFullException;

public class WastePersistenceTest {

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

    private static boolean sameRecord(
            WasteRecord a, WasteRecord b) {

        return a.getRecordId().equals(b.getRecordId())
                && a.getCafeteriaId().equals(b.getCafeteriaId())
                && a.getDate().equals(b.getDate())
                && a.getFoodCategory().equals(b.getFoodCategory())
                && a.getLeftoverQuantity() == b.getLeftoverQuantity()
                && a.getWasteKg() == b.getWasteKg()
                && a.getReason().equals(b.getReason());
    }

    private static void checkInvalidLoad(
            ImpactService service,
            Admin admin,
            String invalidContent,
            String label) throws Exception {

        WasteRecord[] before = service.listWaste(admin);

        Files.writeString(
                WASTE_FILE,
                invalidContent,
                StandardCharsets.UTF_8);

        try {

            service.load();

            check(false, label + " rejected");

        } catch (InvalidWasteRecordException e) {

            check(true, label + " rejected");

            System.out.println(
                    "  Exception: " + e.getMessage());
        }

        WasteRecord[] after = service.listWaste(admin);

        check(
                after.length == before.length,
                label + " - Record count unchanged");

        boolean unchanged = before.length == after.length;

        if (unchanged) {

            for (int i = 0; i < before.length; i++) {

                if (!sameRecord(before[i], after[i])) {
                    unchanged = false;
                }
            }
        }

        check(
                unchanged,
                label + " - Existing records preserved");
    }

    public static void main(String[] args)
            throws Exception {

        Path workingDirectory = Path.of("").toAbsolutePath().normalize();

        if (!workingDirectory.getFileName()
                .toString().startsWith("persistence-test-")) {

            throw new IllegalStateException(
                    "Run inside an isolated persistence-test directory.");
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

        Cafeteria cafeA = new Cafeteria(
                "C001", "Owner A",
                "cafeA@example.com",
                "dummy", true, "Cafe A", "UM");

        Cafeteria cafeB = new Cafeteria(
                "C002", "Owner B",
                "cafeB@example.com",
                "dummy", true, "Cafe B", "UM");

        Admin admin = new Admin(
                "A001", "Admin",
                "admin@example.com",
                "dummy", true);

        System.out.println(
                "\n=== TEST 1: SAVE AND RELOAD ===");

        WasteRecord recordA = impactService.recordWaste(
                cafeA, createRecord(2.5));

        WasteRecord recordB = impactService.recordWaste(
                cafeB, createRecord(4.0));

        check(
                Files.exists(WASTE_FILE),
                "Waste file exists");

        check(
                Files.readAllLines(WASTE_FILE).size() == 2,
                "Two records saved");

        ImpactService reloaded = new ImpactService(reservationService);

        reloaded.load();

        check(
                reloaded.listWaste(admin).length == 2,
                "Two records reloaded");

        check(
                reloaded.listWaste(cafeA).length == 1,
                "Cafe A ownership preserved");

        check(
                reloaded.listWaste(cafeB).length == 1,
                "Cafe B ownership preserved");

        check(
                sameRecord(
                        recordA,
                        reloaded.listWaste(cafeA)[0]),
                "All Cafe A fields preserved");

        check(
                sameRecord(
                        recordB,
                        reloaded.listWaste(cafeB)[0]),
                "All Cafe B fields preserved");

        check(
                reloaded.calculateImpact(admin)
                        .getRecordedWasteKg() == 6.5,
                "Waste total preserved");

        reloaded.load();

        check(
                reloaded.listWaste(admin).length == 2,
                "Repeated load does not duplicate records");

        byte[] originalFile = Files.readAllBytes(WASTE_FILE);

        String originalText = Files.readString(WASTE_FILE);

        String prefix = originalText.endsWith("\n")
                ? originalText
                : originalText + "\n";

        String date = LocalDate.now().toString();

        System.out.println(
                "\n=== TEST 2: CORRUPTED FILE HANDLING ===");

        checkInvalidLoad(
                reloaded, admin,
                prefix + "INVALID-LINE\n",
                "Incorrect field count");

        checkInvalidLoad(
                reloaded, admin,
                prefix + "W-BAD|C001|invalid-date|Rice|5|2.5|Unsold\n",
                "Invalid saved date");

        checkInvalidLoad(
                reloaded, admin,
                prefix + "W-BAD|C001|" + date
                        + "|Rice|abc|2.5|Unsold\n",
                "Invalid saved quantity");

        checkInvalidLoad(
                reloaded, admin,
                prefix + "W-BAD|C001|" + date
                        + "|Rice|5|NaN|Unsold\n",
                "Invalid saved weight");

        checkInvalidLoad(
                reloaded, admin,
                prefix + recordA.getRecordId()
                        + "|C001|" + date
                        + "|Rice|5|2.5|Unsold\n",
                "Duplicate record ID");

        checkInvalidLoad(
                reloaded, admin,
                prefix + "|C001|" + date
                        + "|Rice|5|2.5|Unsold\n",
                "Missing record ID");

        Files.write(WASTE_FILE, originalFile);

        reloaded.load();

        check(
                reloaded.listWaste(admin).length == 2,
                "Valid file restored successfully");

        System.out.println(
                "\n=== TEST 3: FILE WRITE FAILURE ROLLBACK ===");

        Path backup = Path.of("data/waste_records.backup");

        // Temporarily replace the test file with
        // a non-empty directory to force an IOException.
        Files.move(WASTE_FILE, backup);

        try {

            Files.createDirectory(WASTE_FILE);

            Files.writeString(
                    WASTE_FILE.resolve("blocker.txt"),
                    "Test write failure");

            try {

                reloaded.recordWaste(
                        cafeA, createRecord(10.0));

                check(false, "Write failure detected");

            } catch (IOException e) {

                check(true, "Write failure detected");

                System.out.println(
                        "  Exception: " + e.getMessage());
            }

            check(
                    reloaded.listWaste(admin).length == 2,
                    "Failed write rolled back array count");

            check(
                    reloaded.listWaste(cafeA).length == 1,
                    "Failed record not visible to Cafe A");

            check(
                    reloaded.calculateImpact(admin)
                            .getRecordedWasteKg() == 6.5,
                    "Waste total unchanged after failure");

            check(
                    Arrays.equals(
                            originalFile,
                            Files.readAllBytes(backup)),
                    "Original file backup unchanged");

        } finally {

            if (Files.isDirectory(WASTE_FILE)) {

                Files.deleteIfExists(
                        WASTE_FILE.resolve("blocker.txt"));

                Files.delete(WASTE_FILE);
            }

            Files.move(
                    backup,
                    WASTE_FILE,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }

        reloaded.recordWaste(
                cafeA, createRecord(1.0));

        check(
                reloaded.listWaste(admin).length == 3,
                "New submission succeeds after recovery");

        check(
                Files.readAllLines(WASTE_FILE).size() == 3,
                "Recovered file contains three records");

        check(
                reloaded.calculateImpact(admin)
                        .getRecordedWasteKg() == 7.5,
                "Correct total after recovery");

        System.out.println(
                "\n=== TEST 4: STORAGE CAPACITY ===");

        // Generate 1999 valid records directly
        // instead of saving the file 1999 times.
        StringBuilder content = new StringBuilder();

        for (int i = 1; i <= 1999; i++) {

            content.append("W-CAP-")
                    .append(i)
                    .append("|C001|")
                    .append(date)
                    .append("|Rice|1|0.5|Unsold\n");
        }

        Files.writeString(
                WASTE_FILE,
                content.toString(),
                StandardCharsets.UTF_8);

        ImpactService capacityService = new ImpactService(reservationService);

        capacityService.load();

        check(
                capacityService.listWaste(admin).length == 1999,
                "1999 records loaded");

        capacityService.recordWaste(
                cafeA, createRecord(0.5));

        check(
                capacityService.listWaste(admin).length == 2000,
                "2000th record accepted");

        check(
                Files.readAllLines(WASTE_FILE).size() == 2000,
                "2000 records persisted");

        byte[] fullFile = Files.readAllBytes(WASTE_FILE);

        double fullWeight = capacityService.calculateImpact(admin)
                .getRecordedWasteKg();

        try {

            capacityService.recordWaste(
                    cafeA, createRecord(1.0));

            check(false, "2001st record rejected");

        } catch (StorageFullException e) {

            check(true, "2001st record rejected");

            System.out.println(
                    "  Exception: " + e.getMessage());
        }

        check(
                capacityService.listWaste(admin).length == 2000,
                "Array count remains 2000");

        check(
                Arrays.equals(
                        fullFile,
                        Files.readAllBytes(WASTE_FILE)),
                "Full storage file unchanged");

        check(
                capacityService.calculateImpact(admin)
                        .getRecordedWasteKg() == fullWeight,
                "Full storage waste total unchanged");

        System.out.println(
                "\n=== TEST 5: OVERSIZED FILE ===");

        Files.writeString(
                WASTE_FILE,
                Files.readString(WASTE_FILE)
                        + "W-OVERFLOW|C001|" + date
                        + "|Rice|1|0.5|Unsold\n",
                StandardCharsets.UTF_8);

        try {

            capacityService.load();

            check(false, "Oversized file rejected");

        } catch (IOException e) {

            check(true, "Oversized file rejected");

            System.out.println(
                    "  Exception: " + e.getMessage());
        }

        check(
                capacityService.listWaste(admin).length == 2000,
                "Existing array preserved after oversized load");

        check(
                capacityService.calculateImpact(admin)
                        .getRecordedWasteKg() == fullWeight,
                "Existing total preserved after oversized load");

        Files.write(WASTE_FILE, fullFile);

        capacityService.load();

        check(
                capacityService.listWaste(admin).length == 2000,
                "Valid capacity file restored");

        System.out.println("\n=== TEST SUMMARY ===");

        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }
}
