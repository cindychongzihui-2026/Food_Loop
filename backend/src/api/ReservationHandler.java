package api;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import service.UserService;
import service.ReservationService;

import model.User;
import model.Reservation;

import exception.InvalidLoginException;
import exception.InvalidReservationException;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class ReservationHandler implements HttpHandler {

        private final UserService userService;
        private final ReservationService reservationService;

        private final Gson gson = new GsonBuilder()
                        .serializeNulls()
                        .setStrictness(Strictness.STRICT)
                        .create();

        public ReservationHandler(
                        UserService userService,
                        ReservationService reservationService) {

                this.userService = userService;
                this.reservationService = reservationService;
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

                        if (path.equals("/api/reservations")
                                        && method.equalsIgnoreCase("GET")) {

                                handleGetReservations(exchange);

                        } else if (path.matches("/api/reservations/[^/]+/collect")
                                        && method.equalsIgnoreCase("POST")) {

                                handleCollect(exchange);

                        } else {

                                sendError(exchange, 404,
                                                "NOT_FOUND", "Endpoint not found.");
                        }

                } catch (InvalidLoginException e) {

                        sendError(exchange, 401,
                                        "UNAUTHORIZED", e.getMessage());

                } catch (InvalidReservationException e) {

                        sendError(exchange, 409,
                                        "INVALID_RESERVATION", e.getMessage());

                } catch (IllegalStateException e) {

                        sendError(exchange, 409,
                                        "INVALID_RESERVATION", e.getMessage());

                } catch (IllegalArgumentException e) {

                        sendError(exchange, 400,
                                        "INVALID_INPUT", e.getMessage());

                } catch (Exception e) {

                        e.printStackTrace();

                        sendError(exchange, 500,
                                        "INTERNAL_ERROR", "Internal server error.");
                }
        }

        // Get reservations belonging to the current user
        private void handleGetReservations(HttpExchange exchange)
                        throws IOException, InvalidLoginException {

                User user = getAuthenticatedUser(exchange);

                reservationService.expireDue();

                Reservation[] reservations = reservationService.listFor(user);

                JsonArray result = new JsonArray();

                for (int i = 0; i < reservations.length; i++) {

                        result.add(toJson(reservations[i]));
                }

                JsonObject response = new JsonObject();

                response.add("data", result);

                sendResponse(exchange, 200, response);
        }

        // Confirm food collection
        private void handleCollect(HttpExchange exchange)
                        throws IOException, InvalidLoginException,
                        InvalidReservationException {

                User user = getAuthenticatedUser(exchange);

                if (!user.getRole().equals("CAFETERIA")) {

                        sendError(exchange, 403,
                                        "FORBIDDEN",
                                        "Only cafeteria users can confirm collection.");

                        return;
                }

                String path = exchange.getRequestURI().getPath();

                String[] parts = path.split("/");

                String reservationId = parts[3];

                Reservation reservation = reservationService.findById(reservationId);

                if (reservation == null
                                || !reservation.getCafeteriaId()
                                                .equals(user.getUserId())) {

                        sendError(exchange, 404,
                                        "NOT_FOUND", "Reservation not found.");

                        return;
                }

                Reservation collected = reservationService.collect(user, reservationId);

                JsonObject response = new JsonObject();

                response.add("data", toJson(collected));

                sendResponse(exchange, 200, response);
        }

        private JsonObject readJson(HttpExchange exchange)
                        throws IOException {

                String body = new String(
                                exchange.getRequestBody().readAllBytes(),
                                StandardCharsets.UTF_8);

                if (body.isBlank()) {

                        throw new IllegalArgumentException(
                                        "Request body cannot be empty.");
                }

                try {

                        JsonElement parsed = gson.fromJson(body, JsonElement.class);

                        if (parsed == null || !parsed.isJsonObject()) {

                                throw new IllegalArgumentException(
                                                "Request body must be a JSON object.");
                        }

                        return parsed.getAsJsonObject();

                } catch (JsonParseException e) {

                        throw new IllegalArgumentException(
                                        "Invalid JSON request.");
                }
        }

        private String getFoodId(JsonObject body) {

                JsonElement value = body.get("foodId");

                if (value == null
                                || !value.isJsonPrimitive()
                                || !value.getAsJsonPrimitive().isString()) {

                        throw new IllegalArgumentException(
                                        "A valid food ID is required.");
                }

                String foodId = value.getAsString().trim();

                if (foodId.isEmpty()) {

                        throw new IllegalArgumentException(
                                        "Food ID cannot be empty.");
                }

                return foodId;
        }

        private int getQuantity(JsonObject body) {

                JsonElement value = body.get("quantity");

                if (value == null
                                || !value.isJsonPrimitive()
                                || !value.getAsJsonPrimitive().isNumber()) {

                        throw new IllegalArgumentException(
                                        "Quantity must be an integer.");
                }

                int quantity;

                try {

                        quantity = Integer.parseInt(value.getAsString());

                } catch (NumberFormatException e) {

                        throw new IllegalArgumentException(
                                        "Quantity must be a valid integer.");
                }

                return quantity;
        }

        // Authenticate the current user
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

        // Convert Reservation object into JSON
        private JsonObject toJson(Reservation reservation) {

                JsonObject result = new JsonObject();

                result.addProperty("reservationId",
                                reservation.getReservationId());

                result.addProperty("studentId",
                                reservation.getStudentId());

                result.addProperty("foodId",
                                reservation.getFoodId());

                result.addProperty("cafeteriaId",
                                reservation.getCafeteriaId());

                result.addProperty("quantity",
                                reservation.getQuantity());

                result.addProperty("originalUnitPriceCents",
                                reservation.getOriginalUnitPriceCents());

                result.addProperty("reservedUnitPriceCents",
                                reservation.getReservedUnitPriceCents());

                result.addProperty("totalPriceCents",
                                reservation.getTotalPriceCents());

                result.addProperty("moneySavedCents",
                                reservation.calculateMoneySavedCents());

                result.addProperty("reservedAt",
                                reservation.getReservedAt().toString());

                result.addProperty("collectionDeadline",
                                reservation.getCollectionDeadline().toString());

                if (reservation.getCollectedAt() == null) {

                        result.add("collectedAt", JsonNull.INSTANCE);

                } else {

                        result.addProperty("collectedAt",
                                        reservation.getCollectedAt().toString());
                }

                result.addProperty("status",
                                reservation.getStatus().name());

                return result;
        }

        // Allow frontend requests
        private void addCorsHeaders(HttpExchange exchange) {

                exchange.getResponseHeaders().set(
                                "Access-Control-Allow-Origin",
                                "http://localhost:5173");

                exchange.getResponseHeaders().set(
                                "Access-Control-Allow-Methods",
                                "GET, POST, OPTIONS");

                exchange.getResponseHeaders().set(
                                "Access-Control-Allow-Headers",
                                "Content-Type, Authorization");

                exchange.getResponseHeaders().set(
                                "Content-Type",
                                "application/json; charset=UTF-8");
        }

        // Send error response
        private void sendError(
                        HttpExchange exchange,
                        int status,
                        String code,
                        String message) throws IOException {

                JsonObject error = new JsonObject();

                error.addProperty("code", code);
                error.addProperty("message", message);

                JsonObject response = new JsonObject();

                response.add("error", error);

                sendResponse(exchange, status, response);
        }

        // Send JSON response
        private void sendResponse(
                        HttpExchange exchange,
                        int status,
                        JsonObject response) throws IOException {

                byte[] data = gson.toJson(response)
                                .getBytes(StandardCharsets.UTF_8);

                exchange.sendResponseHeaders(status, data.length);

                try (OutputStream output = exchange.getResponseBody()) {

                        output.write(data);
                }
        }
}