 
package api;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import com.google.gson.JsonElement;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import service.UserService;
import model.User;
import model.Student;
import model.Cafeteria;

import exception.DuplicateUserException;
import exception.InvalidLoginException;
import exception.StorageFullException;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class AuthHandler implements HttpHandler {

    private final UserService userService;
    private final Gson gson = new Gson();

    public AuthHandler(UserService userService) {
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

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        try {

            if (path.equals("/api/auth/register")
                    && method.equalsIgnoreCase("POST")) {

                handleRegister(exchange);

            } else if (path.equals("/api/auth/login")
                    && method.equalsIgnoreCase("POST")) {

                handleLogin(exchange);

                        } else if (path.equals("/api/auth/logout")
                    && method.equalsIgnoreCase("POST")) {

                handleLogout(exchange);

            } else {

                sendError(exchange, 404,
                        "NOT_FOUND", "Endpoint not found.");
            }

        } catch (JsonParseException | IllegalStateException e) {

            sendError(exchange, 400,
                    "INVALID_JSON", "Invalid JSON request.");

        } catch (DuplicateUserException e) {

            sendError(exchange, 409,
                    "DUPLICATE_USER", e.getMessage());

        } catch (StorageFullException e) {

            sendError(exchange, 500,
                    "STORAGE_FULL", e.getMessage());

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

    // Register a new Student or Cafeteria
    private void handleRegister(HttpExchange exchange)
        throws IOException, DuplicateUserException, StorageFullException {

        JsonObject body = readJson(exchange);

        String role = getString(body, "role");
        String name = getString(body, "name");
        String email = getString(body, "email");
        String password = getString(body, "password");

        User registeredUser;

        if ("STUDENT".equalsIgnoreCase(role)) {

            String matricNo = getString(body, "matricNo");

            registeredUser = userService.registerStudent(
                    name, email, password, matricNo
            );

        } else if ("CAFETERIA".equalsIgnoreCase(role)) {

            String cafeteriaName =
                    getString(body, "cafeteriaName");

            String location = getString(body, "location");

            registeredUser = userService.registerCafeteria(
                    name, email, password,
                    cafeteriaName, location
            );

        } else {

            throw new IllegalArgumentException(
                    "Only Student and Cafeteria registration are allowed."
            );
        }

        sendSuccess(exchange, 201,
                new DataResponse(toPublicUser(registeredUser)));
    }

    // Login
    private void handleLogin(HttpExchange exchange)
            throws IOException, InvalidLoginException {

        JsonObject body = readJson(exchange);

        String email = getString(body, "email");
        String password = getString(body, "password");

        String token = userService.login(email, password);

        User user = userService.authenticate(token);

        LoginResponse response = new LoginResponse(
                token,
                toPublicUser(user)
        );

        sendSuccess(exchange, 200,
                new DataResponse(response));
    }

        // Logout
    private void handleLogout(HttpExchange exchange)
            throws IOException, InvalidLoginException {

        String authHeader = exchange.getRequestHeaders()
                .getFirst("Authorization");

        // Check Bearer token
        if (authHeader == null
                || !authHeader.startsWith("Bearer ")) {

            throw new InvalidLoginException(
                    "Missing or invalid authorization token."
            );
        }

        String token = authHeader.substring(7).trim();

        if (token.isEmpty()) {
            throw new InvalidLoginException(
                    "Missing or invalid authorization token."
            );
        }

        // Remove session
        userService.logout(token);

        sendSuccess(exchange, 200,
                new DataResponse(null));
    }

    // Read JSON request body
    private JsonObject readJson(HttpExchange exchange)
            throws IOException {

        String body = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
        );

        if (body.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Request body cannot be empty."
            );
        }

        JsonElement parsed;

        try {
            parsed = JsonParser.parseString(body);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("Invalid JSON.");
        }

        if (!parsed.isJsonObject()) {
            throw new IllegalArgumentException(
                    "JSON body must be an object."
            );
        }

        return parsed.getAsJsonObject();
    }

    // Get a String field from JSON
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

    // Convert User into safe public data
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

    // Add CORS headers
    private void addCorsHeaders(HttpExchange exchange) {

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin",
                "http://localhost:5173"
        );

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Methods",
                "GET, POST, PATCH, OPTIONS"
        );

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Headers",
                "Content-Type, Authorization"
        );

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8"
        );
    }

    // Send successful response
    private void sendSuccess(
            HttpExchange exchange,
            int status,
            Object response
    ) throws IOException {

        sendResponse(exchange, status, response);
    }

    // Send error response
    private void sendError(
            HttpExchange exchange,
            int status,
            String code,
            String message
    ) throws IOException {

        ErrorResponse response = new ErrorResponse(
                new ErrorDetails(code, message)
        );

        sendResponse(exchange, status, response);
    }

    // Send JSON response
    private void sendResponse(
            HttpExchange exchange,
            int status,
            Object response
    ) throws IOException {

        byte[] data = gson.toJson(response)
                .getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(status, data.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(data);
        }
    }

    // Response classes

    private static class DataResponse {
        Object data;

        DataResponse(Object data) {
            this.data = data;
        }
    }

    private static class LoginResponse {
        String token;
        PublicUser user;

        LoginResponse(String token, PublicUser user) {
            this.token = token;
            this.user = user;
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
