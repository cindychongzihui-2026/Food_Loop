package service;

import java.math.BigDecimal;
import java.time.LocalDate;
import model.ImpactSummary;

public class ReportService {
        private final ImpactService impactService;

    public ReportService(ImpactService impactService) {
        this.impactService = impactService;
    }

    String generate(model.User actor, model.Reservation[] reservations) {
        if (actor == null || !actor.isActive()
                || (!"CAFETERIA".equals(actor.getRole()) && !"ADMIN".equals(actor.getRole()))) {
            throw new SecurityException("Only active cafeterias and admins can generate reports.");
        }

        return formatReport(impactService.calculateImpact(actor, reservations));
    }
    private String formatReport(ImpactSummary summary) {
        BigDecimal savings = BigDecimal.valueOf(summary.getMoneySavedCents(), 2);

        return "FoodLoop Sustainability Report\n"
                + "Generated on: " + LocalDate.now() + "\n"
                + "Meals rescued: " + summary.getMealsRescued() + "\n"
                + "Money saved: RM " + savings.toPlainString() + "\n"
                + "Recorded food waste: " + summary.getRecordedWasteKg() + " kg\n";
    }
}