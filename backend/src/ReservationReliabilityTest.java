import java.time.LocalDateTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;

import model.Student;
import model.Cafeteria;
import model.FoodItem;
import model.Reservation;
import model.ReservationStatus;

import service.FoodService;
import service.NotificationService;
import service.ReservationService;

import exception.InvalidReservationException;
import exception.StorageFullException;
import exception.InsufficientStockException;

public class ReservationReliabilityTest {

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

        private static FoodItem createFood(
                        FoodService foodService,
                        Cafeteria cafe,
                        String name,
                        int quantity)
                        throws StorageFullException {

                LocalDateTime now = LocalDateTime.now();

                FoodItem food = new FoodItem(
                                "TEMP001",
                                cafe.getUserId(),
                                name,
                                "Surplus food",
                                "Meal",
                                800,
                                400,
                                quantity,
                                quantity,
                                now.minusHours(1),
                                now.plusHours(3),
                                "None",
                                "Halal",
                                true);

                return foodService.addFood(cafe, food);
        }

        public static void main(String[] args) throws Exception {

                FoodService foodService = new FoodService();

                NotificationService notificationService = new NotificationService();

                notificationService.load();

                ReservationService reservationService = new ReservationService(
                                foodService, notificationService);

                reservationService.load();

                Student studentA = new Student(
                                "TEST-S001",
                                "Student A",
                                "studentA@example.com",
                                "dummy",
                                true,
                                "MAT001");

                Student studentB = new Student(
                                "TEST-S002",
                                "Student B",
                                "studentB@example.com",
                                "dummy",
                                true,
                                "MAT002");

                Cafeteria cafe = new Cafeteria(
                                "TEST-C001",
                                "Test Cafe Owner",
                                "cafe@example.com",
                                "dummy",
                                true,
                                "Test Cafe",
                                "UM");

                System.out.println("\n=== E1: EXPIRY TEST ===");

                FoodItem food = createFood(
                                foodService, cafe, "Nasi Lemak", 10);

                String foodId = food.getFoodId();

                Reservation r = reservationService.reserve(
                                studentA, foodId, 3);

                String reservationId = r.getReservationId();

                check(
                                foodService.findById(foodId)
                                                .getAvailableQuantity() == 7,
                                "Initial reserved stock is 7");

                // Simulate a reservation whose deadline has passed.
                LocalDateTime pastDeadline = LocalDateTime.now().minusHours(1);

                LocalDateTime pastReservedAt = pastDeadline.minusHours(1);

                String expiredRecord = reservationId + "|"
                                + studentA.getUserId() + "|"
                                + foodId + "|"
                                + cafe.getUserId() + "|"
                                + "3|800|400|"
                                + pastReservedAt + "|"
                                + pastDeadline + "||RESERVED";

                Files.writeString(
                                Path.of("data", "reservations.txt"),
                                expiredRecord + System.lineSeparator());

                reservationService.load();

                check(
                                reservationService.findById(reservationId)
                                                .isExpired(),
                                "Reservation deadline has passed");

                int studentNotificationsBeforeExpiry = notificationService.listFor(studentA).length;

                int cafeNotificationsBeforeExpiry = notificationService.listFor(cafe).length;

                try {

                        reservationService.cancel(
                                        studentA, reservationId);

                        check(false, "Overdue cancellation rejected");

                } catch (InvalidReservationException e) {

                        check(true, "Overdue cancellation rejected");
                }

                check(
                                reservationService.findById(reservationId)
                                                .getStatus() == ReservationStatus.EXPIRED,
                                "Cancellation automatically expires overdue reservation");

                check(
                                notificationService.listFor(studentA).length == studentNotificationsBeforeExpiry,
                                "Expiry does not notify student");

                check(
                                notificationService.listFor(cafe).length == cafeNotificationsBeforeExpiry,
                                "Expiry does not notify cafeteria");

                check(
                                foodService.findById(foodId)
                                                .getAvailableQuantity() == 7,
                                "Expired reservation does not restore stock");

                try {

                        reservationService.collect(
                                        cafe, reservationId);

                        check(false, "Expired collection rejected");

                } catch (InvalidReservationException e) {

                        check(true, "Expired collection rejected");
                }

                reservationService.expireDue();

                check(
                                foodService.findById(foodId)
                                                .getAvailableQuantity() == 7,
                                "Repeated expiry does not change stock");

                reservationService.load();

                check(
                                reservationService.findById(reservationId)
                                                .getStatus() == ReservationStatus.EXPIRED,
                                "Expired status persisted correctly");

                System.out.println(
                                "\n=== E2: AUTOMATIC EXPIRY DURING RESERVATION ===");

                // Create another food listing
                FoodItem expiryFood = createFood(
                                foodService, cafe, "Fried Rice", 10);

                String expiryFoodId = expiryFood.getFoodId();

                // Create an initial reservation
                Reservation overdueReservation = reservationService.reserve(
                                studentA, expiryFoodId, 3);

                String overdueId = overdueReservation.getReservationId();

                // Simulate an overdue reservation
                LocalDateTime overdueDeadline = LocalDateTime.now().minusHours(1);

                LocalDateTime overdueReservedAt = overdueDeadline.minusHours(1);

                String overdueRecord = overdueId + "|"
                                + studentA.getUserId() + "|"
                                + expiryFoodId + "|"
                                + cafe.getUserId() + "|"
                                + "3|800|400|"
                                + overdueReservedAt + "|"
                                + overdueDeadline + "||RESERVED";

                // Replace only the target reservation record
                Path reservationPath = Path.of("data", "reservations.txt");

                String reservationData = Files.readString(reservationPath);

                String[] records = reservationData.split("\\R");

                for (int i = 0; i < records.length; i++) {

                        if (records[i].startsWith(overdueId + "|")) {

                                records[i] = overdueRecord;
                        }
                }

                Files.writeString(
                                reservationPath,
                                String.join(System.lineSeparator(), records)
                                                + System.lineSeparator());

                reservationService.load();

                check(
                                reservationService.findById(overdueId)
                                                .getStatus() == ReservationStatus.RESERVED,
                                "Overdue reservation initially remains RESERVED");

                check(
                                reservationService.findById(overdueId).isExpired(),
                                "Reservation deadline has passed");

                int e2StudentABefore = notificationService.listFor(studentA).length;

                int e2StudentBBefore = notificationService.listFor(studentB).length;

                int e2CafeBefore = notificationService.listFor(cafe).length;

                // Create a new reservation without manually calling expireDue()
                Reservation newReservation = reservationService.reserve(
                                studentB, expiryFoodId, 2);

                check(
                                reservationService.findById(overdueId)
                                                .getStatus() == ReservationStatus.EXPIRED,
                                "New reservation automatically expires overdue reservation");

                check(
                                newReservation.getStatus() == ReservationStatus.RESERVED,
                                "New reservation succeeds");

                check(
                                foodService.findById(expiryFoodId)
                                                .getAvailableQuantity() == 5,
                                "Expired stock not restored and new stock deducted");

                check(
                                notificationService.listFor(studentA).length == e2StudentABefore,
                                "Expiry does not notify original student");

                check(
                                notificationService.listFor(studentB).length == e2StudentBBefore + 1,
                                "New student receives reservation notification");

                check(
                                notificationService.listFor(cafe).length == e2CafeBefore + 1,
                                "Cafeteria receives only new reservation notification");

                reservationService.load();

                check(
                                reservationService.findById(overdueId)
                                                .getStatus() == ReservationStatus.EXPIRED,
                                "Automatic expiry persisted correctly");

                check(
                                reservationService.findById(
                                                newReservation.getReservationId())
                                                .getStatus() == ReservationStatus.RESERVED,
                                "New reservation persisted correctly");

                System.out.println(
                                "\n=== T1: SIMULTANEOUS RESERVATIONS ===");

                FoodItem lastFood = createFood(
                                foodService, cafe, "Chicken Rice", 1);

                String lastFoodId = lastFood.getFoodId();

                int cafeNotificationsBefore = notificationService.listFor(cafe).length;

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);

                // Each thread stores its result in a separate array index.
                String[] results = new String[2];

                Thread threadA = new Thread(() -> {

                        try {

                                ready.countDown();
                                start.await();

                                reservationService.reserve(
                                                studentA, lastFoodId, 1);

                                results[0] = "SUCCESS";

                        } catch (InsufficientStockException e) {

                                results[0] = "INSUFFICIENT_STOCK";

                        } catch (Exception e) {

                                results[0] = "ERROR: " + e.getMessage();
                        }
                });

                Thread threadB = new Thread(() -> {

                        try {

                                ready.countDown();
                                start.await();

                                reservationService.reserve(
                                                studentB, lastFoodId, 1);

                                results[1] = "SUCCESS";

                        } catch (InsufficientStockException e) {

                                results[1] = "INSUFFICIENT_STOCK";

                        } catch (Exception e) {

                                results[1] = "ERROR: " + e.getMessage();
                        }
                });

                threadA.start();
                threadB.start();

                ready.await();
                start.countDown();

                threadA.join();
                threadB.join();

                System.out.println("Student A: " + results[0]);
                System.out.println("Student B: " + results[1]);

                int successes = 0;
                int rejected = 0;

                for (int i = 0; i < results.length; i++) {

                        if ("SUCCESS".equals(results[i])) {
                                successes++;
                        }

                        if ("INSUFFICIENT_STOCK".equals(results[i])) {
                                rejected++;
                        }
                }

                check(
                                successes == 1,
                                "Exactly one reservation succeeds");

                check(
                                rejected == 1,
                                "Exactly one reservation rejected");

                check(
                                foodService.findById(lastFoodId)
                                                .getAvailableQuantity() == 0,
                                "Final stock is zero");

                int matchingReservations = 0;

                Reservation[] cafeReservations = reservationService.listFor(cafe);

                for (int i = 0; i < cafeReservations.length; i++) {

                        if (cafeReservations[i].getFoodId()
                                        .equals(lastFoodId)) {

                                matchingReservations++;
                        }
                }

                check(
                                matchingReservations == 1,
                                "Only one reservation stored for last portion");

                check(
                                notificationService.listFor(cafe).length == cafeNotificationsBefore + 1,
                                "Only one new cafeteria notification");

                FoodService reloadedFoodService = new FoodService();

                check(
                                reloadedFoodService.findById(lastFoodId)
                                                .getAvailableQuantity() == 0,
                                "Final stock persisted correctly");

                reservationService.load();

                matchingReservations = 0;

                cafeReservations = reservationService.listFor(cafe);

                for (int i = 0; i < cafeReservations.length; i++) {

                        if (cafeReservations[i].getFoodId()
                                        .equals(lastFoodId)) {

                                matchingReservations++;
                        }
                }

                check(
                                matchingReservations == 1,
                                "Only one reservation persisted");

                System.out.println("\n=== TEST SUMMARY ===");

                System.out.println("Passed: " + passed);
                System.out.println("Failed: " + failed);
                System.out.println("Total: " + (passed + failed));

                if (failed > 0) {
                        System.exit(1);
                }
        }
}
