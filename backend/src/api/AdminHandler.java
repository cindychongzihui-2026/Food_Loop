package api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import service.UserService;
import model.User;
import model.Student;
import model.Cafeteria;

import exception.InvalidSessionException;

import java.io.IOException;
import java.io.OutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

public class AdminHandler implements HttpHandler {

    private final UserService userService;
    private final Gson gson = new GsonBuilder()
            .serializeNulls()
            .create();

    public AdminHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        addHeaders(exchange);

        if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if (path.equals("/api/admin/users")
                    && method.equalsIgnoreCase("GET")) {
                handleListUsers(exchange);
            } else if (path.equals("/api/admin/users/overview")
                    && method.equalsIgnoreCase("GET")) {

                handleUserOverview(exchange);

            } else if (path.startsWith("/api/admin/users/")
                    && method.equalsIgnoreCase("PATCH")) {
                handleSetActive(exchange);
            } else {
                sendError(exchange, 404, "NOT_FOUND", "Endpoint not found.");
            }

        } catch (InvalidSessionException e) {
            sendError(exchange, 401, "INVALID_SESSION",
                    "Missing, invalid, or expired session token.");
        } catch (SecurityException e) {
            sendError(exchange, 403, "FORBIDDEN",
                    "You do not have permission to perform this action.");
        } catch (IllegalArgumentException e) {
            sendError(exchange, 400, "INVALID_INPUT", e.getMessage());
        } catch (Exception e) {
            // Do not expose internal exception details to clients.
            e.printStackTrace();
            sendError(exchange, 500, "INTERNAL_ERROR",
                    "Internal server error.");
        }
    }

    private void handleListUsers(HttpExchange exchange)
            throws IOException, InvalidSessionException {
        User admin = getAuthenticatedUser(exchange);
        User[] users = userService.listUsers(admin);

        PublicUser[] result = new PublicUser[users.length];
        for (int i = 0; i < users.length; i++) {
            result[i] = toPublicUser(users[i]);
        }

        sendSuccess(exchange, 200, new DataResponse(result));
    }

    private void handleSetActive(HttpExchange exchange)
            throws IOException, InvalidSessionException {
        User admin = getAuthenticatedUser(exchange);

        String path = exchange.getRequestURI().getPath();
        String userId = path.substring("/api/admin/users/".length());
        if (userId.isBlank() || userId.contains("/")) {
            throw new IllegalArgumentException("Invalid user ID.");
        }

        JsonObject body = readJson(exchange);
        if (!body.has("active") || body.get("active").isJsonNull()
                || !body.get("active").isJsonPrimitive()
                || !body.getAsJsonPrimitive("active").isBoolean()) {
            throw new IllegalArgumentException("Active must be true or false.");
        }
        boolean active = body.get("active").getAsBoolean();

        // Check Admin permission before looking up the target user.
        // listUsers performs the service's Admin permission check.
        userService.listUsers(admin);

        User targetUser = userService.findById(userId);
        if (targetUser == null) {
            sendError(exchange, 404, "NOT_FOUND", "User not found.");
            return;
        }

        userService.setActive(admin, userId, active);
        User updatedUser = userService.findById(userId);
        sendSuccess(exchange, 200,
                new DataResponse(toPublicUser(updatedUser)));
    }

    private User getAuthenticatedUser(HttpExchange exchange)
            throws InvalidSessionException {
        String authHeader = exchange.getRequestHeaders()
                .getFirst("Authorization");

        if (authHeader == null ||
                !authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw new InvalidSessionException(
                    "Missing or invalid session token.");
        }

        String token = authHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new InvalidSessionException(
                    "Missing or invalid session token.");
        }

        return userService.authenticate(token);
    }

    private JsonObject readJson(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8);
        if (body.isBlank()) {
            throw new IllegalArgumentException(
                    "Request body cannot be empty.");
        }

        try (JsonReader reader = new JsonReader(new StringReader(body))) {
            reader.setStrictness(Strictness.STRICT);
            JsonElement parsed = JsonParser.parseReader(reader);

            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IllegalArgumentException(
                        "Request body contains unexpected trailing content.");
            }
            if (parsed == null || !parsed.isJsonObject()) {
                throw new IllegalArgumentException(
                        "Request body must be a JSON object.");
            }
            return parsed.getAsJsonObject();

        } catch (IOException | com.google.gson.JsonParseException e) {
            throw new IllegalArgumentException("Invalid JSON format.");
        }
    }

    private PublicUser toPublicUser(User user) {
        PublicUser result = new PublicUser();
        result.userId = user.getUserId();
        result.role = user.getRole();
        result.name = user.getName();
        result.email = user.getEmail();
        result.active = user.isActive();

        if (user instanceof Student) {
            result.matricNo = ((Student) user).getMatricNo();
        } else if (user instanceof Cafeteria) {
            Cafeteria cafeteria = (Cafeteria) user;
            result.cafeteriaName = cafeteria.getCafeteriaName();
            result.location = cafeteria.getLocation();
        }
        return result;
    }

    private void addHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin",
                "http://localhost:5173");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods",
                "GET, POST, PATCH, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers",
                "Content-Type, Authorization");
        exchange.getResponseHeaders().set("Content-Type",
                "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
    }

    private void sendSuccess(HttpExchange exchange, int status, Object response)
            throws IOException {
        sendResponse(exchange, status, response);
    }

    private void sendError(HttpExchange exchange, int status, String code,
            String message) throws IOException {
        sendResponse(exchange, status,
                new ErrorResponse(new ErrorDetails(code, message)));
    }

    private void sendResponse(HttpExchange exchange, int status, Object response)
            throws IOException {
        byte[] data = gson.toJson(response).getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, data.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(data);
        }
    }

    private static class DataResponse {
        Object data;

        DataResponse(Object data) {
            this.data = data;
        }
    }

    private static class PublicUser {
        String userId;
        String role;
        String name;
        String email;
        boolean active;
        String matricNo;
        String cafeteriaName;
        String location;
    }

    private static class ErrorResponse {
        ErrorDetails error;

        ErrorResponse(ErrorDetails error) {
            this.error = error;
        }
    }

    private static class ErrorDetails {
        String code;
        String message;

        ErrorDetails(String code, String message) {
            this.code = code;
            this.message = message;
        }
    }

    private void handleUserOverview(HttpExchange exchange)
            throws IOException, InvalidSessionException {

        User admin = getAuthenticatedUser(exchange);

        User[] users = userService.listUsers(admin);

        int activeCount = 0;
        int inactiveCount = 0;
        int studentCount = 0;
        int cafeteriaCount = 0;

        PublicUser[] publicUsers = new PublicUser[users.length];

        for (int i = 0; i < users.length; i++) {

            User user = users[i];

            publicUsers[i] = toPublicUser(user);

            if (user.isActive()) {
                activeCount++;
            } else {
                inactiveCount++;
            }

            if (user.getRole().equals("STUDENT")) {
                studentCount++;

            } else if (user.getRole().equals("CAFETERIA")) {
                cafeteriaCount++;
            }
        }

        JsonObject data = new JsonObject();

        data.addProperty("totalUsers", users.length);
        data.addProperty("activeUsers", activeCount);
        data.addProperty("inactiveUsers", inactiveCount);
        data.addProperty("studentCount", studentCount);
        data.addProperty("cafeteriaCount", cafeteriaCount);

        data.add("users", gson.toJsonTree(publicUsers));

        sendSuccess(exchange, 200,
                new DataResponse(data));
    }
}
