package api;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import exception.InvalidSessionException;
import service.ReportService;
import service.UserService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Handles sustainability report requests. */
public class ReportHandler implements HttpHandler {
    private final UserService users;
    private final ReportService reports;

    public ReportHandler(UserService users, ReportService reports) {
        this.users = users;
        this.reports = reports;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            var headers = exchange.getResponseHeaders();
            headers.set("Cache-Control", "no-store");
            headers.set("Access-Control-Allow-Origin", "http://localhost:5173");
            headers.set("Access-Control-Allow-Methods", "GET, OPTIONS");
            headers.set("Access-Control-Allow-Headers", "Authorization");

            String method = exchange.getRequestMethod();
            if ("OPTIONS".equals(method)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            JsonObject response = new JsonObject();
            int status;

            try {
                if (!"/api/reports".equals(exchange.getRequestURI().getPath())) {
                    status = 404;
                    response = error("NOT_FOUND", "Endpoint not found.");
                } else if (!"GET".equals(method)) {
                    status = 405;
                    response = error("METHOD_NOT_ALLOWED", "Use GET.");
                } else {
                    String auth = exchange.getRequestHeaders().getFirst("Authorization");
                    if (auth == null || !auth.startsWith("Bearer ")) {
                        throw new InvalidSessionException("Sign in first.");
                    }

                    var actor = users.authenticate(auth.substring(7).trim());
                    response.addProperty("data", reports.generate(actor));
                    status = 200;
                }
            } catch (InvalidSessionException e) {
                status = 401;
                response = error("INVALID_SESSION", e.getMessage());
            } catch (SecurityException e) {
                status = 403;
                response = error("FORBIDDEN", e.getMessage());
            }

            byte[] bytes = response.toString().getBytes(StandardCharsets.UTF_8);
            headers.set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    private static JsonObject error(String code, String message) {
        JsonObject details = new JsonObject();
        details.addProperty("code", code);
        details.addProperty("message", message);
        JsonObject response = new JsonObject();
        response.add("error", details);
        return response;
    }
}
