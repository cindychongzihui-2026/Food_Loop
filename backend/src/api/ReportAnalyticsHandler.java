package api;

import com.google.gson.JsonObject;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import exception.InvalidSessionException;

import service.UserService;
import service.ReportAnalyticsService;

import model.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Handles sustainability analytics requests. */
public class ReportAnalyticsHandler
        implements HttpHandler {

    private final UserService userService;

    private final ReportAnalyticsService analyticsService;

    public ReportAnalyticsHandler(
            UserService userService,
            ReportAnalyticsService analyticsService) {

        this.userService = userService;

        this.analyticsService = analyticsService;
    }

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try (exchange) {

            var headers = exchange.getResponseHeaders();

            headers.set("Cache-Control", "no-store");

            headers.set(
                    "Access-Control-Allow-Origin",
                    "http://localhost:5173");

            headers.set(
                    "Access-Control-Allow-Methods",
                    "GET, OPTIONS");

            headers.set(
                    "Access-Control-Allow-Headers",
                    "Authorization");

            String method = exchange.getRequestMethod();

            if ("OPTIONS".equals(method)) {

                exchange.sendResponseHeaders(204, -1);

                return;
            }

            JsonObject response = new JsonObject();

            int status;

            try {

                if (!"/api/reports/analytics".equals(
                        exchange.getRequestURI().getPath())) {

                    status = 404;

                    response = error(
                            "NOT_FOUND",
                            "Endpoint not found.");

                } else if (!"GET".equals(method)) {

                    status = 405;

                    response = error(
                            "METHOD_NOT_ALLOWED",
                            "Use GET.");

                } else {

                    String auth = exchange
                            .getRequestHeaders()
                            .getFirst("Authorization");

                    if (auth == null
                            || !auth.startsWith("Bearer ")) {

                        throw new InvalidSessionException(
                                "Sign in first.");
                    }

                    User actor = userService.authenticate(
                            auth.substring(7).trim());

                    String period = readPeriod(
                            exchange.getRequestURI().getQuery());

                    JsonObject data = analyticsService.generate(
                            actor, period);

                    response.add("data", data);

                    status = 200;
                }

            } catch (InvalidSessionException e) {

                status = 401;

                response = error(
                        "INVALID_SESSION",
                        e.getMessage());

            } catch (SecurityException e) {

                status = 403;

                response = error(
                        "FORBIDDEN",
                        e.getMessage());

            } catch (IllegalArgumentException e) {

                status = 400;

                response = error(
                        "INVALID_INPUT",
                        e.getMessage());

            } catch (IOException e) {

                status = 500;

                response = error(
                        "STORAGE_ERROR",
                        "Unable to generate analytics report.");

            } catch (Exception e) {

                status = 500;

                response = error(
                        "INTERNAL_ERROR",
                        "Unable to generate analytics report.");

                e.printStackTrace();
            }

            byte[] bytes = response.toString()
                    .getBytes(StandardCharsets.UTF_8);

            headers.set(
                    "Content-Type",
                    "application/json; charset=UTF-8");

            exchange.sendResponseHeaders(
                    status, bytes.length);

            exchange.getResponseBody().write(bytes);
        }
    }

    private String readPeriod(String query) {

        if (query == null || query.isBlank()) {
            return "ALL";
        }

        return switch (query) {

            case "period=7" -> "7";

            case "period=30" -> "30";

            case "period=ALL" -> "ALL";

            default -> throw new IllegalArgumentException(
                    "Period must be 7, 30 or ALL.");
        };
    }

    private JsonObject error(
            String code, String message) {

        JsonObject details = new JsonObject();

        details.addProperty("code", code);

        details.addProperty("message", message);

        JsonObject response = new JsonObject();

        response.add("error", details);

        return response;
    }
}
