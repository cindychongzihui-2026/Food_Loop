package api;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import exception.AIServiceException;
import exception.InvalidSessionException;
import service.ImpactService;
import service.UserService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Handles impact statistics and AI recommendation requests. */
public class ImpactReadHandler implements HttpHandler {
    private final UserService users;
    private final ImpactService impact;
    private final ImpactAPI api;

    public ImpactReadHandler(UserService users, ImpactService impact, ImpactAPI api) {
        this.users = users;
        this.impact = impact;
        this.api = api;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            var headers = exchange.getResponseHeaders();
            headers.set("Cache-Control", "no-store");
            headers.set("Access-Control-Allow-Origin", "http://localhost:5173");
            headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            headers.set("Access-Control-Allow-Headers", "Authorization, Content-Type");

            String path = exchange.getRequestURI().getPath();
            boolean summaryRoute = "/api/impact".equals(path);
            boolean adviceRoute = "/api/ai/advice".equals(path);
            if (!summaryRoute && !adviceRoute) {
                sendError(exchange, 404, "NOT_FOUND", "Endpoint not found.");
                return;
            }

            String method = exchange.getRequestMethod();
            if ("OPTIONS".equals(method)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String expected = summaryRoute ? "GET" : "POST";
            if (!expected.equals(method)) {
                headers.set("Allow", expected + ", OPTIONS");
                sendError(exchange, 405, "METHOD_NOT_ALLOWED", "Use " + expected + ".");
                return;
            }

            JsonObject response = new JsonObject();
            try {
                String auth = exchange.getRequestHeaders().getFirst("Authorization");
                if (auth == null || !auth.startsWith("Bearer ")) {
                    throw new InvalidSessionException("Sign in first.");
                }
                var actor = users.authenticate(auth.substring(7).trim());
                if (summaryRoute) {
                    var summary = impact.calculateImpact(actor);
                    JsonObject data = new JsonObject();
                    data.addProperty("mealsRescued", summary.getMealsRescued());
                    data.addProperty("moneySavedCents", summary.getMoneySavedCents());
                    if ("CAFETERIA".equals(actor.getRole()) || "ADMIN".equals(actor.getRole())) {
                        data.addProperty("recordedWasteKg", summary.getRecordedWasteKg());
                    }
                    response.add("data", data);
                } else {
                    response.addProperty("data", api.generateAdvice(actor));
                }
            } catch (InvalidSessionException error) {
                sendError(exchange, 401,
                        "INVALID_SESSION",
                        "Missing, invalid, or expired session token.");
                return;
            } catch (SecurityException error) {
                sendError(exchange, 403, "FORBIDDEN", error.getMessage());
                return;
            } catch (AIServiceException error) {
                sendError(exchange, 502, "AI_PROVIDER_ERROR", error.getMessage());
                return;
            }
            send(exchange, 200, response);
        }
    }

    private static void sendError(HttpExchange exchange, int status, String code, String message)
            throws IOException {
        JsonObject error = new JsonObject();
        error.addProperty("code", code);
        error.addProperty("message", message);
        JsonObject response = new JsonObject();
        response.add("error", error);
        send(exchange, status, response);
    }

    private static void send(HttpExchange exchange, int status, JsonObject response) throws IOException {
        byte[] bytes = response.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
