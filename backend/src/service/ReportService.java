package service;

import java.math.BigDecimal;
import java.time.LocalDate;
import model.ImpactSummary;

public class ReportService {
    private String formatReport(ImpactSummary summary) {
        BigDecimal savings = BigDecimal.valueOf(summary.getMoneySavedCents(), 2);

        return "FoodLoop Sustainability Report\n"
                + "Generated on: " + LocalDate.now() + "\n"
                + "Meals rescued: " + summary.getMealsRescued() + "\n"
                + "Money saved: RM " + savings.toPlainString() + "\n"
                + "Recorded food waste: " + summary.getRecordedWasteKg() + " kg\n";
    }
}