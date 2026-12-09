
package model;

import java.time.LocalDateTime;

/** Represents a food reservation and its collection details. */
public class Reservation {

    private final String reservationId;
    private final String studentId;
    private final String foodId;
    private final String cafeteriaId;

    private final int quantity;

    private final long originalUnitPriceCents;
    private final long reservedUnitPriceCents;

    private final LocalDateTime reservedAt;
    private final LocalDateTime collectionDeadline;

    private LocalDateTime collectedAt;
    private ReservationStatus status;

    public Reservation(
            String reservationId,
            String studentId,
            String foodId,
            String cafeteriaId,
            int quantity,
            long originalUnitPriceCents,
            long reservedUnitPriceCents,
            LocalDateTime reservedAt,
            LocalDateTime collectionDeadline,
            LocalDateTime collectedAt,
            ReservationStatus status) {

        this.reservationId = reservationId;
        this.studentId = studentId;
        this.foodId = foodId;
        this.cafeteriaId = cafeteriaId;
        this.quantity = quantity;
        this.originalUnitPriceCents = originalUnitPriceCents;
        this.reservedUnitPriceCents = reservedUnitPriceCents;
        this.reservedAt = reservedAt;
        this.collectionDeadline = collectionDeadline;
        this.collectedAt = collectedAt;
        this.status = status;
    }

    public String getReservationId() {
        return reservationId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getFoodId() {
        return foodId;
    }

    public String getCafeteriaId() {
        return cafeteriaId;
    }

    public int getQuantity() {
        return quantity;
    }

    public long getOriginalUnitPriceCents() {
        return originalUnitPriceCents;
    }

    public long getReservedUnitPriceCents() {
        return reservedUnitPriceCents;
    }

    public LocalDateTime getReservedAt() {
        return reservedAt;
    }

    public LocalDateTime getCollectionDeadline() {
        return collectionDeadline;
    }

    public LocalDateTime getCollectedAt() {
        return collectedAt;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public long getTotalPriceCents() {
        return reservedUnitPriceCents * quantity;
    }

    public long calculateMoneySavedCents() {
        if (status != ReservationStatus.COLLECTED) {
            return 0;
        }

        return (originalUnitPriceCents
                - reservedUnitPriceCents) * quantity;
    }

    public boolean isExpired() {
        return !LocalDateTime.now()
                .isBefore(collectionDeadline);
    }

    public void markCollected() {
        if (status != ReservationStatus.RESERVED
                || isExpired()) {
            throw new IllegalStateException(
                    "Reservation cannot be collected.");
        }

        status = ReservationStatus.COLLECTED;
        collectedAt = LocalDateTime.now();
    }

    public void markCancelled() {
        if (status != ReservationStatus.RESERVED
                || isExpired()) {
            throw new IllegalStateException(
                    "Reservation cannot be cancelled.");
        }

        status = ReservationStatus.CANCELLED;
    }

    public void markExpired() {
        if (status != ReservationStatus.RESERVED
                || !isExpired()) {
            throw new IllegalStateException(
                    "Reservation cannot be expired.");
        }

        status = ReservationStatus.EXPIRED;
    }
}