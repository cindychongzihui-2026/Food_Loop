
package api;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import service.UserService;
import model.User;
import model.Student;
import model.Cafeteria;

import exception.InvalidLoginException;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class UserHandler implements HttpHandler {

    private final UserService userService;
    private final Gson gson = new Gson();

    public UserHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        addCorsHeaders(exchange);

        if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if (path.equals("/api/users/me")
                    && method.equalsIgnoreCase("GET")) {

                handleGetProfile(exchange);

            } else if (path.equals("/api/users/me")
                    && method.equalsIgnoreCase("PATCH")) {

                handleUpdateProfile(exchange);

            } else if (path.equals("/api/users/me/password")
                    && method.equalsIgnoreCase("POST")) {

                handleChangePassword(exchange);

            } else {
                sendError(exchange, 404,
                        "NOT_FOUND", "Endpoint not found.");
            }

        } catch (InvalidLoginException e) {

            sendError(exchange, 401,
                    "UNAUTHORIZED", e.getMessage());

        } catch (IllegalArgumentException e) {

            sendError(exchange, 400,
                    "INVALID_INPUT", e.getMessage());

        } catch (Exception e) {

            e.printStackTrace();

            sendError(exchange, 500,
                    "INTERNAL_ERROR", "Internal server error.");
        }
    }

    // Get current user's profile
    private void handleGetProfile(HttpExchange exchange)
            throws IOException, InvalidLoginException {

        User user = getAuthenticatedUser(exchange);

        sendSuccess(exchange, 200,
                new DataResponse(toPublicUser(user)));
    }

    // Update current user's name
    private void handleUpdateProfile(HttpExchange exchange)
            throws IOException, InvalidLoginException {

        User user = getAuthenticatedUser(exchange);

        JsonObject body = readJson(exchange);
        String name = getString(body, "name");

        userService.updateProfile(user, name);

        sendSuccess(exchange, 200,
                new DataResponse(toPublicUser(user)));
    }

    // Change current user's password
    private void handleChangePassword(HttpExchange exchange)
            throws IOException, InvalidLoginException {

        User user = getAuthenticatedUser(exchange);

        JsonObject body = readJson(exchange);

        String oldPassword = getString(body, "oldPassword");
        String newPassword = getString(body, "newPassword");

        userService.changePassword(
                user, oldPassword, newPassword);

        sendSuccess(exchange, 200,
                new DataResponse(null));
    }

    // Authenticate using Bearer token
    private User getAuthenticatedUser(HttpExchange exchange)
            throws InvalidLoginException {

        String authHeader = exchange.getRequestHeaders()
                .getFirst("Authorization");

        if (authHeader == null
                || !authHeader.startsWith("Bearer ")) {

            throw new InvalidLoginException(
                    "Missing or invalid authorization token.");
        }

        String token = authHeader.substring(7).trim();

        return userService.authenticate(token);
    }

    // Read and validate JSON request body
    private JsonObject readJson(HttpExchange exchange)
            throws IOException {

        String body = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8);

        if (body.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Request body cannot be empty.");
        }

        try {
            JsonElement element = JsonParser.parseString(body);

            if (!element.isJsonObject()) {
                throw new IllegalArgumentException(
                        "Request body must be a JSON object.");
            }

            return element.getAsJsonObject();

        } catch (JsonParseException e) {
            throw new IllegalArgumentException(
                    "Invalid JSON format.");
        }
    }

    private String getString(JsonObject body, String field) {

        if (!body.has(field) || body.get(field).isJsonNull()) {
            return null;
        }

        JsonElement value = body.get(field);

        if (!value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(
                    field + " must be a string."
            );
        }

        return value.getAsString();
    }

    // Public user data only; never expose passwordHash
    private PublicUser toPublicUser(User user) {

        PublicUser result = new PublicUser();

        result.userId = user.getUserId();
        result.role = user.getRole();
        result.name = user.getName();
        result.email = user.getEmail();
        result.active = user.isActive();

        if (user instanceof Student) {
            result.matricNo =
                    ((Student) user).getMatricNo();

        } else if (user instanceof Cafeteria) {

            Cafeteria cafeteria = (Cafeteria) user;

            result.cafeteriaName =
                    cafeteria.getCafeteriaName();

            result.location = cafeteria.getLocation();
        }

        return result;
    }

    private void addCorsHeaders(HttpExchange exchange) {

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin",
                "http://localhost:5173");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Methods",
                "GET, POST, PATCH, OPTIONS");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Headers",
                "Content-Type, Authorization");

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8");
    }

    private void sendSuccess(
            HttpExchange exchange,
            int status,
            Object response) throws IOException {

        sendResponse(exchange, status, response);
    }

    private void sendError(
            HttpExchange exchange,
            int status,
            String code,
            String message) throws IOException {

        sendResponse(exchange, status,
                new ErrorResponse(new ErrorDetails(code, message)));
    }

    private void sendResponse(
            HttpExchange exchange,
            int status,
            Object response) throws IOException {

        byte[] data = gson.toJson(response)
                .getBytes(StandardCharsets.UTF_8);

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
}

