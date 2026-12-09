
package service;

import model.Reservation;
import model.ReservationStatus;
import model.User;
import model.FoodItem;

import exception.InvalidReservationException;
import exception.StorageFullException;
import exception.InvalidQuantityException;
import exception.InsufficientStockException;

import util.FileManager;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;

/** Manages food reservations, cancellation, collection and expiration. */
public class ReservationService {

    private static final String RESERVATION_FILE = "data/reservations.txt";

    private Reservation[] reservations = new Reservation[2000];

    private int reservationCount = 0;

    private final FoodService foodService;

    private final NotificationService notificationService;

    public ReservationService(
            FoodService foodService,
            NotificationService notificationService) {

        this.foodService = foodService;
        this.notificationService = notificationService;
    }

    private void validateStudent(User actor)
            throws InvalidReservationException {

        if (actor == null || !actor.isActive()
                || !actor.getRole().equals("STUDENT")) {

            throw new InvalidReservationException(
                    "Only active students can perform this operation.");
        }
    }

    private FoodItem findFoodForReservation(String foodId)
            throws InvalidReservationException {

        try {

            return foodService.findById(foodId);

        } catch (IllegalArgumentException e) {

            throw new InvalidReservationException(e.getMessage());
        }
    }

    private void validateFood(FoodItem food, int quantity)
            throws InvalidReservationException,
            InvalidQuantityException,
            InsufficientStockException {

        if (quantity <= 0) {

            throw new InvalidQuantityException(
                    "Reservation quantity must be greater than zero.");
        }

        if (food == null) {

            throw new InvalidReservationException(
                    "Food item not found.");
        }

        if (!food.isActive()) {

            throw new InvalidReservationException(
                    "This food listing is inactive.");
        }

        if (food.isExpired()) {

            throw new InvalidReservationException(
                    "The collection deadline has passed.");
        }

        if (quantity > food.getAvailableQuantity()) {

            throw new InsufficientStockException(
                    "Not enough food stock available.");
        }
    }

    private void checkCapacity()
            throws StorageFullException {

        if (reservationCount >= reservations.length) {

            throw new StorageFullException(
                    "Reservation storage is full.");
        }
    }

    private String generateReservationId() {

        String reservationId;

        do {

            reservationId = "R-" + UUID.randomUUID().toString();

        } while (findById(reservationId) != null);

        return reservationId;
    }

    private Reservation createReservation(
            User actor, FoodItem food, int quantity) {

        return new Reservation(
                generateReservationId(),
                actor.getUserId(),
                food.getFoodId(),
                food.getCafeteriaId(),
                quantity,
                food.getOriginalPriceCents(),
                food.getDiscountedPriceCents(),
                LocalDateTime.now(),
                food.getCollectionDeadline(),
                null,
                ReservationStatus.RESERVED);
    }

    private Reservation validateCancellation(
            User actor, String reservationId)
            throws InvalidReservationException {

        validateStudent(actor);

        Reservation r = findById(reservationId);

        if (r == null) {

            throw new InvalidReservationException(
                    "Reservation not found.");
        }

        if (!r.getStudentId().equals(actor.getUserId())) {

            throw new InvalidReservationException(
                    "This reservation does not belong to you.");
        }

        if (r.getStatus() != ReservationStatus.RESERVED) {

            throw new InvalidReservationException(
                    "This reservation cannot be cancelled.");
        }

        if (r.isExpired()) {

            throw new InvalidReservationException(
                    "Collection deadline has passed.");
        }

        return r;
    }

    private void sendNotification(String userId, String message) {

        try {

            notificationService.add(userId, message);

        } catch (StorageFullException | IOException
                | IllegalArgumentException e) {

            System.err.println(
                    "Failed to send notification: "
                            + e.getMessage());
        }
    }

    private String shortOrderId(Reservation r) {

        String id = r.getReservationId();

        if (id.startsWith("R-")) {
            id = id.substring(2);
        }

        return "#" + id.substring(
                0, Math.min(8, id.length()))
                .toUpperCase(java.util.Locale.ROOT);
    }

    private String notificationFoodName(Reservation r) {

        try {

            FoodItem food = foodService.findById(r.getFoodId());

            return food == null
                    ? "food"
                    : food.getFoodName();

        } catch (IllegalArgumentException e) {

            return "food";
        }
    }

    private void notifyReservationCreated(Reservation r) {

        String order = shortOrderId(r);
        String food = notificationFoodName(r);

        sendNotification(
                r.getStudentId(),
                "Your reservation " + order
                        + " for " + r.getQuantity()
                        + " portion(s) of " + food
                        + " has been created successfully. "
                        + "Please collect your food before the deadline.");

        sendNotification(
                r.getCafeteriaId(),
                "A student has reserved "
                        + r.getQuantity()
                        + " portion(s) of " + food
                        + ". Order " + order + ".");
    }

    private void notifyReservationCancelled(Reservation r) {

        String order = shortOrderId(r);
        String food = notificationFoodName(r);

        sendNotification(
                r.getStudentId(),
                "Your reservation " + order
                        + " for " + food
                        + " has been cancelled successfully.");

        sendNotification(
                r.getCafeteriaId(),
                "Order " + order
                        + " for " + r.getQuantity()
                        + " portion(s) of " + food
                        + " has been cancelled by the student.");
    }

    private void notifyReservationCollected(Reservation r) {

        String order = shortOrderId(r);
        String food = notificationFoodName(r);

        sendNotification(
                r.getStudentId(),
                "Your reservation " + order
                        + " for " + r.getQuantity()
                        + " portion(s) of " + food
                        + " has been collected successfully. "
                        + "Thank you for helping reduce food waste!");

        sendNotification(
                r.getCafeteriaId(),
                "Order " + order
                        + " for " + r.getQuantity()
                        + " portion(s) of " + food
                        + " has been collected successfully.");
    }

    /** Creates a reservation and updates available stock. */
    public synchronized Reservation reserve(
            User actor, String foodId, int quantity)
            throws InvalidReservationException,
            InvalidQuantityException,
            InsufficientStockException,
            StorageFullException,
            IOException {

        // 1. Validate student
        validateStudent(actor);

        // Update expired reservations
        expireDue();

        // 2. Validate quantity
        if (quantity <= 0) {

            throw new InvalidQuantityException(
                    "Reservation quantity must be greater than zero.");
        }

        // 3. Find and validate food
        FoodItem food = findFoodForReservation(foodId);

        validateFood(food, quantity);

        // 4. Check reservation storage capacity
        checkCapacity();

        // 5. Create reservation object
        Reservation r = createReservation(
                actor, food, quantity);

        // 6. Deduct food stock
        try {

            foodService.reduceStock(foodId, quantity);

        } catch (IllegalArgumentException e) {

            throw new InvalidReservationException(
                    e.getMessage());

        } catch (IllegalStateException e) {

            throw new IOException(
                    "Failed to save food stock.", e);
        }

        // 7. Add reservation to array
        reservations[reservationCount] = r;

        reservationCount++;

        // 8. Save reservation
        try {

            save();

        } catch (IOException e) {

            // Remove reservation from memory
            reservationCount--;

            reservations[reservationCount] = null;

            // Restore deducted food stock
            try {

                foodService.restoreStock(foodId, quantity);

            } catch (RuntimeException rollbackError) {

                e.addSuppressed(rollbackError);

                System.err.println(
                        "CRITICAL: Failed to restore food stock for "
                                + foodId);

                throw new IOException(
                        "Reservation failed and stock rollback failed.", e);
            }

            throw e;
        }

        // 9. Send notifications after successful saving
        notifyReservationCreated(r);

        // 10. Return successful reservation
        return r;
    }

    /** Cancels an eligible reservation and restores stock when permitted. */
    public synchronized Reservation cancel(
            User actor, String reservationId)
            throws InvalidReservationException, IOException {

        // Validate student before updating reservations
        validateStudent(actor);

        // Update expired reservations
        expireDue();

        // 1. Validate cancellation request
        Reservation r = validateCancellation(
                actor, reservationId);

        // 2. Find the associated food
        FoodItem food = findFoodForReservation(
                r.getFoodId());

        // 3. Check whether stock can be restored
        boolean shouldRestoreStock = food.isActive() && !food.isExpired();

        // 4. Create backup before changing status
        Reservation original = copyReservation(r);

        // 5. Mark reservation as cancelled
        try {

            r.markCancelled();

        } catch (IllegalStateException e) {

            throw new InvalidReservationException(
                    e.getMessage());
        }

        // 6. Save cancelled reservation
        try {

            save();

        } catch (IOException e) {

            restoreReservation(original);

            throw e;
        }

        // 7. Restore stock if food is still eligible
        if (shouldRestoreStock) {

            try {

                if (food.isActive() && !food.isExpired()) {

                    foodService.restoreStock(
                            r.getFoodId(),
                            r.getQuantity());
                }

            } catch (RuntimeException e) {

                // Restore original reservation in memory
                restoreReservation(original);

                IOException failure = new IOException(
                        "Failed to restore food stock.", e);

                // Restore original reservation in file
                try {

                    save();
                } catch (IOException rollbackError) {

                    // Keep the last successfully saved reservation status.
                    restoreReservation(r);

                    failure.addSuppressed(rollbackError);

                    System.err.println(
                            "CRITICAL: Cancellation rollback failed for "
                                    + reservationId
                                    + ". Manual data recovery required.");

                    throw new IOException(
                            "Cancellation failed and rollback failed.",
                            failure);
                }

                throw failure;
            }
        }

        // 8. Send notifications after successful cancellation
        notifyReservationCancelled(r);

        // 9. Return cancelled reservation
        return r;
    }

    public Reservation findById(String reservationId) {

        for (int i = 0; i < reservationCount; i++) {

            if (reservations[i].getReservationId().equals(reservationId)) {

                return reservations[i];
            }
        }

        return null;
    }

    /** Retrieves reservations according to user permissions. */
    public Reservation[] listFor(User actor) {

        Reservation[] temp = new Reservation[reservationCount];

        int count = 0;

        for (int i = 0; i < reservationCount; i++) {

            Reservation r = reservations[i];

            if (actor.getRole().equals("STUDENT")
                    && r.getStudentId().equals(actor.getUserId())) {

                temp[count] = r;
                count++;

            } else if (actor.getRole().equals("CAFETERIA")
                    && r.getCafeteriaId().equals(actor.getUserId())) {

                temp[count] = r;
                count++;

            } else if (actor.getRole().equals("ADMIN")) {

                temp[count] = r;
                count++;
            }
        }

        Reservation[] result = new Reservation[count];

        for (int i = 0; i < count; i++) {

            result[i] = temp[i];
        }

        return result;
    }

    /** Retrieves successfully collected reservations. */
    public Reservation[] listCollected() {

        int count = 0;

        for (int i = 0; i < reservationCount; i++) {

            if (reservations[i].getStatus() == ReservationStatus.COLLECTED) {

                count++;
            }
        }

        Reservation[] result = new Reservation[count];

        int index = 0;

        for (int i = 0; i < reservationCount; i++) {

            if (reservations[i].getStatus() == ReservationStatus.COLLECTED) {

                result[index] = reservations[i];
                index++;
            }
        }

        return result;
    }

    private Reservation copyReservation(Reservation r) {

        return new Reservation(
                r.getReservationId(),
                r.getStudentId(),
                r.getFoodId(),
                r.getCafeteriaId(),
                r.getQuantity(),
                r.getOriginalUnitPriceCents(),
                r.getReservedUnitPriceCents(),
                r.getReservedAt(),
                r.getCollectionDeadline(),
                r.getCollectedAt(),
                r.getStatus());
    }

    private void restoreReservation(Reservation original) {

        for (int i = 0; i < reservationCount; i++) {

            if (reservations[i].getReservationId()
                    .equals(original.getReservationId())) {

                reservations[i] = original;

                return;
            }
        }
    }

    /** Updates reservations that have passed their collection deadline. */
    public synchronized void expireDue() throws IOException {

        Reservation[] backup = new Reservation[reservationCount];

        boolean changed = false;

        for (int i = 0; i < reservationCount; i++) {

            Reservation r = reservations[i];

            if (r.getStatus() == ReservationStatus.RESERVED
                    && r.isExpired()) {

                backup[i] = copyReservation(r);

                r.markExpired();

                changed = true;
            }
        }

        if (changed) {

            try {

                save();

            } catch (IOException e) {

                for (int i = 0; i < reservationCount; i++) {

                    if (backup[i] != null) {

                        reservations[i] = backup[i];
                    }
                }

                throw e;
            }
        }
    }

    /** Confirms successful food collection. */
    public synchronized Reservation collect(User actor, String reservationId)
            throws InvalidReservationException, IOException {

        if (actor == null || !actor.isActive()
                || !actor.getRole().equals("CAFETERIA")) {

            throw new InvalidReservationException(
                    "Only active cafeteria users can confirm collection.");
        }

        expireDue();

        Reservation r = findById(reservationId);

        if (r == null) {

            throw new InvalidReservationException(
                    "Reservation not found.");
        }

        if (!r.getCafeteriaId().equals(actor.getUserId())) {

            throw new InvalidReservationException(
                    "This reservation does not belong to your cafeteria.");
        }

        if (r.getStatus() != ReservationStatus.RESERVED) {

            throw new InvalidReservationException(
                    "This reservation cannot be collected.");
        }

        if (r.isExpired()) {

            throw new InvalidReservationException(
                    "Collection deadline has passed.");
        }

        Reservation original = copyReservation(r);

        try {

            r.markCollected();

        } catch (IllegalStateException e) {

            throw new InvalidReservationException(
                    e.getMessage());
        }

        try {

            save();

        } catch (IOException e) {

            for (int i = 0; i < reservationCount; i++) {

                if (reservations[i].getReservationId()
                        .equals(reservationId)) {

                    reservations[i] = original;
                    break;
                }
            }

            throw e;
        }

        // Automatically notify the student after successful collection
        // Notify both parties after successful collection
        notifyReservationCollected(r);

        return r;
    }

    /** Saves reservation records to persistent storage. */
    public void save() throws IOException {

        String[] records = new String[reservationCount];

        for (int i = 0; i < reservationCount; i++) {

            Reservation r = reservations[i];

            String collectedAt = "";

            if (r.getCollectedAt() != null) {

                collectedAt = r.getCollectedAt().toString();
            }

            records[i] = r.getReservationId() + "|"
                    + r.getStudentId() + "|"
                    + r.getFoodId() + "|"
                    + r.getCafeteriaId() + "|"
                    + r.getQuantity() + "|"
                    + r.getOriginalUnitPriceCents() + "|"
                    + r.getReservedUnitPriceCents() + "|"
                    + r.getReservedAt() + "|"
                    + r.getCollectionDeadline() + "|"
                    + collectedAt + "|"
                    + r.getStatus();
        }

        FileManager.writeLines(
                RESERVATION_FILE,
                records,
                reservationCount);
    }

    /** Loads reservation records from persistent storage. */
    public void load() throws IOException {

        FileManager.ensureFileExists(RESERVATION_FILE);

        String[] records = FileManager.readLines(
                RESERVATION_FILE,
                reservations.length);

        Reservation[] loaded = new Reservation[reservations.length];

        int count = 0;

        for (int i = 0; i < records.length; i++) {

            String[] parts = records[i].split("\\|", -1);

            if (parts.length != 11) {

                throw new IOException(
                        "Invalid reservation record at line " + (i + 1));
            }

            try {

                String reservationId = parts[0];
                String studentId = parts[1];
                String foodId = parts[2];
                String cafeteriaId = parts[3];

                int quantity = Integer.parseInt(parts[4]);

                long originalUnitPriceCents = Long.parseLong(parts[5]);
                long reservedUnitPriceCents = Long.parseLong(parts[6]);

                LocalDateTime reservedAt = LocalDateTime.parse(parts[7]);

                LocalDateTime collectionDeadline = LocalDateTime.parse(parts[8]);

                LocalDateTime collectedAt = null;

                if (!parts[9].isEmpty()) {

                    collectedAt = LocalDateTime.parse(parts[9]);
                }

                ReservationStatus status = ReservationStatus.valueOf(parts[10]);

                Reservation r = new Reservation(
                        reservationId,
                        studentId,
                        foodId,
                        cafeteriaId,
                        quantity,
                        originalUnitPriceCents,
                        reservedUnitPriceCents,
                        reservedAt,
                        collectionDeadline,
                        collectedAt,
                        status);

                loaded[count] = r;
                count++;

            } catch (RuntimeException e) {

                throw new IOException(
                        "Invalid reservation at line " + (i + 1), e);
            }
        }

        reservations = loaded;
        reservationCount = count;
    }

    public synchronized boolean hasPendingReservations(String foodId) {

        for (int i = 0; i < reservationCount; i++) {

            Reservation reservation = reservations[i];

            if (reservation.getFoodId().equals(foodId)
                    && reservation.getStatus() == ReservationStatus.RESERVED
                    && !reservation.isExpired()) {

                return true;
            }
        }

        return false;
    }
}
