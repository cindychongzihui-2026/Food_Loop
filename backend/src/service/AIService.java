package service;

/** Provides AI-generated sustainability advice using aggregate waste records. */
public class AIService {
    private final ImpactService impactService;
    private final AIHelper helper = new AIHelper();

    public AIService(ImpactService impactService) {
        this.impactService = impactService;
    }

    /** Validates access and requests recommendations through AIHelper. */
    public String advise(model.User actor) throws exception.AIServiceException {
        checkAdvisorAccess(actor);
        model.WasteRecord[] records = impactService.listWaste(actor);

        if (records.length == 0) {
            return "No waste records yet. Add a waste record before requesting recommendations.";
        }

        return helper.ask(buildPrompt(records));
    }

    /** Builds an AI prompt using aggregate waste information. */
    private String buildPrompt(model.WasteRecord[] records) {

        double wasteKg = 0;
        long leftoverPortions = 0;

        for (model.WasteRecord record : records) {
            wasteKg += record.getWasteKg();
            leftoverPortions += record.getLeftoverQuantity();
        }
        return "Suggest three practical ways a campus cafeteria can reduce food waste.\n"
                + "Number of waste records: " + records.length + "\n"
                + "Total leftover portions: " + leftoverPortions + "\n"
                + "Total recorded waste: " + String.format(java.util.Locale.US, "%.2f", wasteKg) + " kg\n"
                + "Give three short, numbered suggestions in plain text. Do not infer trends, causes, serving sizes, or consumption from these aggregate figures. Clearly distinguish recorded waste weight from leftover portion count.";
    }

    /** Restricts AI advice to active cafeteria accounts. */
    private void checkAdvisorAccess(model.User actor) {
        if (actor == null || !actor.isActive() || !"CAFETERIA".equals(actor.getRole())) {
            throw new SecurityException("Only active cafeteria accounts can use the AI advisor.");
        }
    }

}
