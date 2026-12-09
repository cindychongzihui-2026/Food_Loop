package model;

/** Stores calculated sustainability impact statistics. */
public class ImpactSummary {
    private final long mealsRescued;
    private final long moneySavedCents;
    private final double recordedWasteKg;

    public ImpactSummary(long mealsRescued, long moneySavedCents, double recordedWasteKg) {
        this.mealsRescued = mealsRescued;
        this.moneySavedCents = moneySavedCents;
        this.recordedWasteKg = recordedWasteKg;
    }

    public long getMealsRescued() {
        return mealsRescued;
    }

    public long getMoneySavedCents() {
        return moneySavedCents;
    }

    public double getRecordedWasteKg() {
        return recordedWasteKg;
    }
}
