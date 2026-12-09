package service;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import model.User;
import model.Reservation;
import model.ReservationStatus;
import model.WasteRecord;

import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Calculates sustainability analytics for selected periods. */
public class ReportAnalyticsService {

    private final ReservationService reservationService;
    private final ImpactService impactService;

    public ReportAnalyticsService(
            ReservationService reservationService,
            ImpactService impactService) {

        this.reservationService = reservationService;
        this.impactService = impactService;
    }

    /** Generates sustainability analytics for the selected period. */
    public JsonObject generate(User actor, String period)
            throws IOException {

        // Permission validation

        if (actor == null || !actor.isActive()) {
            throw new SecurityException(
                    "An active account is required.");
        }

        if (!"CAFETERIA".equals(actor.getRole())
                && !"ADMIN".equals(actor.getRole())) {

            throw new SecurityException(
                    "Only cafeterias and admins can view reports.");
        }

        LocalDate today = LocalDate.now();

        LocalDate startDate = switch (period) {

            case "7" -> today.minusDays(6);

            case "30" -> today.minusDays(29);

            case "ALL" -> null;

            default -> throw new IllegalArgumentException(
                    "Period must be 7, 30 or ALL.");
        };

        Reservation[] reservations;

        // Obtain a stable reservation snapshot.

        synchronized (reservationService) {

            reservationService.expireDue();

            Reservation[] source = reservationService.listFor(actor);

            reservations = new Reservation[source.length];

            for (int i = 0; i < source.length; i++) {

                Reservation r = source[i];

                reservations[i] = new Reservation(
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
        }

        WasteRecord[] wasteRecords = impactService.listWaste(actor);

        // Main statistics

        long mealsRescued = 0;
        long moneySavedCents = 0;
        long leftoverPortions = 0;

        double recordedWasteKg = 0;

        int totalWasteRecords = 0;

        // Reservation status counters

        int reservedCount = 0;
        int collectedCount = 0;
        int cancelledCount = 0;
        int expiredCount = 0;

        // Daily trend: last 7 or 30 days

        int trendDays = "7".equals(period) ? 7 : 30;

        LocalDate trendStart = today.minusDays(trendDays - 1);

        long[] dailyMeals = new long[trendDays];

        // Waste category arrays

        String[] categoryNames = new String[wasteRecords.length];

        double[] categoryWeights = new double[wasteRecords.length];

        int categoryCount = 0;

        // Waste reason arrays

        String[] reasonNames = new String[wasteRecords.length];

        int[] reasonTotals = new int[wasteRecords.length];

        int reasonCount = 0;

        // Process reservations

        for (Reservation reservation : reservations) {

            LocalDate reservedDate = reservation.getReservedAt().toLocalDate();

            // Reservation status statistics are based
            // on the original reservation date.

            if (isWithinPeriod(
                    reservedDate, startDate, today)) {

                switch (reservation.getStatus()) {

                    case RESERVED -> reservedCount++;

                    case COLLECTED -> collectedCount++;

                    case CANCELLED -> cancelledCount++;

                    case EXPIRED -> expiredCount++;
                }
            }

            // Sustainability impact is based on
            // successful collection date.

            if (reservation.getStatus() != ReservationStatus.COLLECTED
                    || reservation.getCollectedAt() == null) {

                continue;
            }

            LocalDate collectedDate = reservation.getCollectedAt().toLocalDate();

            if (isWithinPeriod(
                    collectedDate, startDate, today)) {

                mealsRescued += reservation.getQuantity();

                moneySavedCents += reservation.calculateMoneySavedCents();
            }

            long index = ChronoUnit.DAYS.between(
                    trendStart, collectedDate);

            if (index >= 0 && index < trendDays) {

                dailyMeals[(int) index] += reservation.getQuantity();
            }
        }

        // Process waste records

        for (WasteRecord record : wasteRecords) {

            if (!isWithinPeriod(
                    record.getDate(), startDate, today)) {

                continue;
            }

            totalWasteRecords++;

            recordedWasteKg += record.getWasteKg();

            leftoverPortions += record.getLeftoverQuantity();

            // Group waste by food category

            int categoryIndex = findIndex(
                    categoryNames,
                    categoryCount,
                    record.getFoodCategory().trim());

            if (categoryIndex == -1) {

                categoryIndex = categoryCount;

                categoryNames[categoryCount] = record.getFoodCategory().trim();

                categoryCount++;
            }

            categoryWeights[categoryIndex] += record.getWasteKg();

            // Group waste by reason

            int reasonIndex = findIndex(
                    reasonNames,
                    reasonCount,
                    record.getReason().trim());

            if (reasonIndex == -1) {

                reasonIndex = reasonCount;

                reasonNames[reasonCount] = record.getReason().trim();

                reasonCount++;
            }

            reasonTotals[reasonIndex]++;
        }

        // Build JSON response

        JsonObject result = new JsonObject();

        result.addProperty("period", period);

        result.addProperty(
                "generatedOn", today.toString());

        result.addProperty(
                "scope",
                "ADMIN".equals(actor.getRole())
                        ? "SYSTEM"
                        : "CAFETERIA");

        result.addProperty(
                "mealsRescued", mealsRescued);

        result.addProperty(
                "moneySavedCents", moneySavedCents);

        result.addProperty(
                "recordedWasteKg", recordedWasteKg);

        result.addProperty(
                "leftoverPortions", leftoverPortions);

        result.addProperty(
                "totalWasteRecords", totalWasteRecords);

        // Reservation performance

        JsonObject statuses = new JsonObject();

        statuses.addProperty("reserved", reservedCount);
        statuses.addProperty("collected", collectedCount);
        statuses.addProperty("cancelled", cancelledCount);
        statuses.addProperty("expired", expiredCount);

        result.add("reservationStatuses", statuses);

        // Daily meals rescued

        JsonArray trend = new JsonArray();

        for (int i = 0; i < trendDays; i++) {

            JsonObject item = new JsonObject();

            item.addProperty(
                    "date",
                    trendStart.plusDays(i).toString());

            item.addProperty(
                    "mealsRescued", dailyMeals[i]);

            trend.add(item);
        }

        result.add("dailyTrend", trend);

        // Waste by category

        JsonArray categories = new JsonArray();

        for (int i = 0; i < categoryCount; i++) {

            JsonObject item = new JsonObject();

            item.addProperty(
                    "category", categoryNames[i]);

            item.addProperty(
                    "wasteKg", categoryWeights[i]);

            categories.add(item);
        }

        result.add("wasteByCategory", categories);

        // Sort waste reasons by frequency

        for (int i = 0; i < reasonCount - 1; i++) {

            for (int j = i + 1; j < reasonCount; j++) {

                if (reasonTotals[j] > reasonTotals[i]) {

                    int tempTotal = reasonTotals[i];

                    reasonTotals[i] = reasonTotals[j];

                    reasonTotals[j] = tempTotal;

                    String tempName = reasonNames[i];

                    reasonNames[i] = reasonNames[j];

                    reasonNames[j] = tempName;
                }
            }
        }

        JsonArray reasons = new JsonArray();

        for (int i = 0; i < reasonCount; i++) {

            JsonObject item = new JsonObject();

            item.addProperty(
                    "reason", reasonNames[i]);

            item.addProperty(
                    "count", reasonTotals[i]);

            reasons.add(item);
        }

        result.add("wasteReasons", reasons);

        return result;
    }

    private boolean isWithinPeriod(
            LocalDate date,
            LocalDate start,
            LocalDate end) {

        if (date == null || date.isAfter(end)) {
            return false;
        }

        return start == null || !date.isBefore(start);
    }

    private int findIndex(
            String[] values,
            int count,
            String target) {

        for (int i = 0; i < count; i++) {

            if (values[i].equalsIgnoreCase(target)) {

                return i;
            }
        }

        return -1;
    }
}
