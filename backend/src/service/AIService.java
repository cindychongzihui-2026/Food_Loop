package service;

import model.ImpactSummary;

public class AIService {
        private final ImpactService impactService;

    public AIService(ImpactService impactService) {
        this.impactService = impactService;
    }

    private String buildPrompt(model.User actor) {
        checkAdvisorAccess(actor);
        model.WasteRecord[] records = impactService.listWaste(actor);

        double wasteKg = 0;
        for (model.WasteRecord record : records) {
            wasteKg += record.getWasteKg();
        }

        return "Suggest three practical ways a campus cafeteria can reduce food waste.\n"
                + "Number of waste records: " + records.length + "\n"
                + "Total recorded waste: " + wasteKg + " kg\n"
                + "Use these totals and avoid guessing what caused the waste.";
    }
        private void checkAdvisorAccess(model.User actor) {
        if (actor == null || !actor.isActive() || !"CAFETERIA".equals(actor.getRole())) {
            throw new SecurityException("Only active cafeteria accounts can use the AI advisor.");
        }
    }
        private String readApiKey() throws exception.AIServiceException {
        String key = System.getenv("FOODLOOP_AI_API_KEY");

        if (key == null || key.isBlank()) {
            throw new exception.AIServiceException("AI API key is not configured.");
        }

        return key;
    }
        private String sendRequest(java.net.http.HttpRequest request)
            throws exception.AIServiceException {
        try {
            var response = java.net.http.HttpClient.newBuilder()
        .connectTimeout(java.time.Duration.ofSeconds(10))
        .build()
                    .send(request, java.net.http.HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new exception.AIServiceException(
                        "AI provider returned HTTP " + response.statusCode() + ".");
            }

            return response.body();
        } catch (java.io.IOException error) {
            throw new exception.AIServiceException("Could not reach the AI provider.");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new exception.AIServiceException("The AI request was interrupted.");
        }
    }
}