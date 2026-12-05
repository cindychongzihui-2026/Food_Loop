import java.time.LocalDateTime;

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

public class CancellationIntegrationTest {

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
                        String foodName)
                        throws StorageFullException {

                LocalDateTime now = LocalDateTime.now();

                FoodItem food = new FoodItem(
                                "TEMP001",
                                cafe.getUserId(),
                                foodName,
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

                return foodService.addFood(cafe, food);
        }

        public static void main(String[] args) throws Exception {

                // Initialize services
                FoodService foodService = new FoodService();

                NotificationService notificationService = new NotificationService();

                notificationService.load();

                ReservationService reservationService = new ReservationService(
                                foodService, notificationService);

                reservationService.load();

                // Create test users
                Student student = new Student(
                                "TEST-S001",
                                "Test Student",
                                "student@example.com",
                                "dummy",
                                true,
                                "MAT001");

                Student otherStudent = new Student(
                                "TEST-S002",
                                "Other Student",
                                "other@example.com",
                                "dummy",
                                true,
                                "MAT002");

                Student inactiveStudent = new Student(
                                "TEST-S001",
                                "Test Student",
                                "student@example.com",
                                "dummy",
                                false,
                                "MAT001");

                Cafeteria cafe = new Cafeteria(
                                "TEST-C001",
                                "Test Cafe Owner",
                                "cafe@example.com",
                                "dummy",
                                true,
                                "Test Cafe",
                                "UM");

                System.out.println("\n=== CREATE RESERVATION ===");

                FoodItem food = createFood(
                                foodService, cafe, "Nasi Lemak");

                String foodId = food.getFoodId();

                Reservation r = reservationService.reserve(
                                student, foodId, 3);

                String reservationId = r.getReservationId();

                check(
                                foodService.findById(foodId)
                                                .getAvailableQuantity() == 7,
                                "Stock deducted from 10 to 7");

                check(
                                r.getStatus() == ReservationStatus.RESERVED,
                                "Initial status is RESERVED");

                int studentNotificationsBefore = notificationService.listFor(student).length;

                int cafeNotificationsBefore = notificationService.listFor(cafe).length;

                System.out.println("\n=== INVALID CANCELLATIONS ===");

                try {

                        reservationService.cancel(
                                        otherStudent, reservationId);

                        check(false, "Other student rejected");

                } catch (InvalidReservationException e) {

                        check(true, "Other student rejected");
                }

                try {

                        reservationService.cancel(
                                        cafe, reservationId);

                        check(false, "Cafeteria cancellation rejected");

                } catch (InvalidReservationException e) {

                        check(true, "Cafeteria cancellation rejected");
                }

                try {

                        reservationService.cancel(
                                        inactiveStudent, reservationId);

                        check(false, "Inactive student rejected");

                } catch (InvalidReservationException e) {

                        check(true, "Inactive student rejected");
                }

                try {

                        reservationService.cancel(
                                        student, "NON-EXISTENT");

                        check(false, "Non-existent reservation rejected");

                } catch (InvalidReservationException e) {

                        check(true, "Non-existent reservation rejected");
                }

                check(
                                foodService.findById(foodId)
                                                .getAvailableQuantity() == 7,
                                "Invalid cancellations do not change stock");

                check(
                                reservationService.findById(reservationId)
                                                .getStatus() == ReservationStatus.RESERVED,
                                "Invalid cancellations do not change status");

                check(
                                notificationService.listFor(student).length == studentNotificationsBefore,
                                "Invalid cancellations do not notify student");

                check(
                                notificationService.listFor(cafe).length == cafeNotificationsBefore,
                                "Invalid cancellations do not notify cafeteria");

                System.out.println("\n=== SUCCESSFUL CANCELLATION ===");

                Reservation cancelled = reservationService.cancel(
                                student, reservationId);

                check(
                                cancelled.getStatus() == ReservationStatus.CANCELLED,
                                "Reservation status is CANCELLED");

                check(
                                foodService.findById(foodId)
                                                .getAvailableQuantity() == 10,
                                "Stock restored from 7 to 10");

                check(
                                cancelled.getCollectedAt() == null,
                                "CollectedAt remains null");

                check(
                                cancelled.getQuantity() == 3,
                                "Original reservation quantity retained");

                check(
                                cancelled.getTotalPriceCents() == 1200,
                                "Original reservation price retained");

                check(
                                cancelled.calculateMoneySavedCents() == 0,
                                "Cancelled reservation contributes no savings");

                check(
                                notificationService.listFor(student).length == studentNotificationsBefore + 1,
                                "Student receives cancellation notification");

                check(
                                notificationService.listFor(cafe).length == cafeNotificationsBefore + 1,
                                "Cafeteria receives cancellation notification");

                System.out.println("\n=== DOUBLE CANCELLATION ===");

                try {

                        reservationService.cancel(
                                        student, reservationId);

                        check(false, "Double cancellation rejected");

                } catch (InvalidReservationException e) {

                        check(true, "Double cancellation rejected");
                }

                check(
                                foodService.findById(foodId)
                                                .getAvailableQuantity() == 10,
                                "Double cancellation does not restore extra stock");

                check(
                                notificationService.listFor(student).length == studentNotificationsBefore + 1,
                                "Double cancellation does not notify student");

                check(
                                notificationService.listFor(cafe).length == cafeNotificationsBefore + 1,
                                "Double cancellation does not notify cafeteria");

                System.out.println("\n=== INACTIVE FOOD CANCELLATION ===");

                FoodItem inactiveFood = createFood(
                                foodService, cafe, "Fried Rice");

                String inactiveFoodId = inactiveFood.getFoodId();

                Reservation inactiveFoodReservation = reservationService.reserve(
                                student, inactiveFoodId, 2);

                foodService.deactivateFood(cafe, inactiveFoodId);

                check(
                                !foodService.findById(inactiveFoodId).isActive(),
                                "Food listing is inactive");

                Reservation inactiveCancelled = reservationService.cancel(
                                student,
                                inactiveFoodReservation.getReservationId());

                check(
                                inactiveCancelled.getStatus() == ReservationStatus.CANCELLED,
                                "Inactive food reservation can be cancelled");

                check(
                                foodService.findById(inactiveFoodId)
                                                .getAvailableQuantity() == 8,
                                "Inactive food stock is not restored");

                System.out.println("\n=== COLLECTED RESERVATION ===");

                FoodItem collectedFood = createFood(
                                foodService, cafe, "Chicken Rice");

                String collectedFoodId = collectedFood.getFoodId();

                Reservation collectedReservation = reservationService.reserve(
                                student, collectedFoodId, 2);

                reservationService.collect(
                                cafe,
                                collectedReservation.getReservationId());

                check(
                                collectedReservation.getStatus() == ReservationStatus.COLLECTED,
                                "Reservation successfully collected");

                try {

                        reservationService.cancel(
                                        student,
                                        collectedReservation.getReservationId());

                        check(false, "Collected reservation cannot be cancelled");

                } catch (InvalidReservationException e) {

                        check(true, "Collected reservation cannot be cancelled");
                }

                check(
                                foodService.findById(collectedFoodId)
                                                .getAvailableQuantity() == 8,
                                "Collected food stock remains unchanged");

                System.out.println("\n=== PERSISTENCE TEST ===");

                FoodService reloadedFoodService = new FoodService();

                NotificationService reloadedNotificationService = new NotificationService();

                reloadedNotificationService.load();

                ReservationService reloadedReservationService = new ReservationService(
                                reloadedFoodService,
                                reloadedNotificationService);

                reloadedReservationService.load();

                check(
                                reloadedFoodService.findById(foodId)
                                                .getAvailableQuantity() == 10,
                                "Restored stock persisted correctly");

                check(
                                reloadedReservationService
                                                .findById(reservationId)
                                                .getStatus() == ReservationStatus.CANCELLED,
                                "Cancelled status persisted correctly");

                check(
                                reloadedFoodService.findById(inactiveFoodId)
                                                .getAvailableQuantity() == 8,
                                "Inactive food stock persisted correctly");

                check(
                                !reloadedFoodService
                                                .findById(inactiveFoodId).isActive(),
                                "Inactive food status persisted correctly");

                check(
                                reloadedReservationService
                                                .findById(inactiveFoodReservation
                                                                .getReservationId())
                                                .getStatus() == ReservationStatus.CANCELLED,
                                "Inactive food cancellation persisted");

                check(
                                reloadedReservationService
                                                .findById(collectedReservation
                                                                .getReservationId())
                                                .getStatus() == ReservationStatus.COLLECTED,
                                "Collected status persisted correctly");

                check(
                                reloadedNotificationService.listFor(student).length == notificationService
                                                .listFor(student).length,
                                "Student notifications persisted");

                check(
                                reloadedNotificationService.listFor(cafe).length == notificationService
                                                .listFor(cafe).length,
                                "Cafeteria notifications persisted");

                System.out.println("\n=== TEST SUMMARY ===");

                System.out.println("Passed: " + passed);
                System.out.println("Failed: " + failed);
                System.out.println("Total: " + (passed + failed));

                if (failed > 0) {

                        System.exit(1);
                }
        }
}