package service;

public class AIService {
    private final ImpactService impactService;

    public AIService(ImpactService impactService) {
        this.impactService = impactService;
    }

    public String advise(model.User actor) throws exception.AIServiceException {
        checkAdvisorAccess(actor);
        model.WasteRecord[] records = impactService.listWaste(actor);

        if (records.length == 0) {
            return "No waste records yet. Add a waste record before requesting recommendations.";
        }

        var request = buildGeminiRequest(buildPrompt(records));
        return readGeminiAdvice(sendRequest(request));
    }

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

            if (response.statusCode() == 503) {
                throw new exception.AIServiceException(
                        "Gemini is temporarily unavailable. Please try again later.");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new exception.AIServiceException(
                        "AI provider returned HTTP " + response.statusCode() + ".");
            }

            return response.body();
        } catch (java.net.http.HttpTimeoutException error) {

            throw new exception.AIServiceException(
                    "The AI request timed out. Please try again later.");

        } catch (java.io.IOException error) {

            throw new exception.AIServiceException(
                    "Could not reach the AI provider.");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new exception.AIServiceException("The AI request was interrupted.");
        }
    }

    private java.net.http.HttpRequest buildGeminiRequest(String prompt)
            throws exception.AIServiceException {
        String text = prompt.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n");

        String body = "{\"contents\":[{\"parts\":[{\"text\":\"" + text + "\"}]}]}";

        return java.net.http.HttpRequest.newBuilder()
                .uri(java.net.URI.create(
                        "https://generativelanguage.googleapis.com/v1beta/models/"
                                + "gemini-3.1-flash-lite:generateContent"))
                .timeout(java.time.Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", readApiKey())
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body))
                .build();
    }

    private String readGeminiAdvice(String body)
            throws exception.AIServiceException {

        try {
            var reply = com.google.gson.JsonParser
                    .parseString(body).getAsJsonObject();

            var candidates = reply.getAsJsonArray("candidates");

            if (candidates != null && !candidates.isEmpty()) {

                var content = candidates.get(0)
                        .getAsJsonObject()
                        .getAsJsonObject("content");

                var parts = content == null
                        ? null
                        : content.getAsJsonArray("parts");

                StringBuilder advice = new StringBuilder();

                if (parts != null) {

                    for (var item : parts) {

                        var part = item.getAsJsonObject();

                        if (part.has("thought")) {

                            var thought = part.get("thought");

                            if (!thought.isJsonPrimitive()
                                    || !thought.getAsJsonPrimitive()
                                            .isBoolean()) {

                                throw new exception.AIServiceException(
                                        "Gemini returned an unreadable reply.");
                            }

                            if (thought.getAsBoolean()) {
                                continue;
                            }
                        }

                        if (part.has("text")) {

                            var text = part.get("text");

                            if (!text.isJsonPrimitive()
                                    || !text.getAsJsonPrimitive()
                                            .isString()) {

                                throw new exception.AIServiceException(
                                        "Gemini returned an unreadable reply.");
                            }

                            advice.append(text.getAsString());
                        }
                    }
                }

                if (!advice.toString().isBlank()) {
                    return advice.toString();
                }
            }

        } catch (com.google.gson.JsonParseException
                | IllegalStateException
                | ClassCastException
                | UnsupportedOperationException error) {

            throw new exception.AIServiceException(
                    "Gemini returned an unreadable reply.");
        }

        throw new exception.AIServiceException(
                "Gemini returned no advice.");
    }

}