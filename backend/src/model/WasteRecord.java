
package model;

import java.time.LocalDate;

/** Represents a cafeteria food waste record. */
public class WasteRecord {

    private final String recordId;
    private final String cafeteriaId;
    private final LocalDate date;
    private final String foodCategory;
    private final int leftoverQuantity;
    private final double wasteKg;
    private final String reason;

    public WasteRecord(String recordId,
                       String cafeteriaId,
                       LocalDate date,
                       String foodCategory,
                       int leftoverQuantity,
                       double wasteKg,
                       String reason) {

        this.recordId = recordId;
        this.cafeteriaId = cafeteriaId;
        this.date = date;
        this.foodCategory = foodCategory;
        this.leftoverQuantity = leftoverQuantity;
        this.wasteKg = wasteKg;
        this.reason = reason;
    }

    public String getRecordId() {
        return recordId;
    }

    public String getCafeteriaId() {
        return cafeteriaId;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getFoodCategory() {
        return foodCategory;
    }

    public int getLeftoverQuantity() {
        return leftoverQuantity;
    }

    public double getWasteKg() {
        return wasteKg;
    }

    public String getReason() {
        return reason;
    }
}