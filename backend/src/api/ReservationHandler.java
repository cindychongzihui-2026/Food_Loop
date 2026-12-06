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
import service.FoodService;
import service.FoodImageService;
import service.OrderSeenService;

import model.User;
import model.Reservation;
import model.ReservationStatus;
import model.FoodItem;
import model.Cafeteria;

import exception.InvalidSessionException;
import exception.InvalidReservationException;
import exception.InvalidQuantityException;
import exception.InsufficientStockException;
import exception.StorageFullException;
import exception.InvalidFoodException;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class ReservationHandler implements HttpHandler {

        private final UserService userService;
        private final ReservationService reservationService;
        private final FoodService foodService;
        private final FoodImageService imageService;
        private final OrderSeenService orderSeenService;

        private final Gson gson = new GsonBuilder()
                        .serializeNulls()
                        .setStrictness(Strictness.STRICT)
                        .create();

        public ReservationHandler(
                        UserService userService,
                        ReservationService reservationService,
                        FoodService foodService,
                        FoodImageService imageService,
                        OrderSeenService orderSeenService) {

                this.userService = userService;
                this.reservationService = reservationService;
                this.foodService = foodService;
                this.imageService = imageService;
                this.orderSeenService = orderSeenService;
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
                        } else if (path.equals("/api/reservations/overview")
                                        && method.equalsIgnoreCase("GET")) {

                                handleGetReservationOverview(exchange);

                        } else if (path.equals("/api/reservations/history")
                                        && method.equalsIgnoreCase("GET")) {

                                handleReservationHistory(exchange);

                        } else if (path.equals("/api/reservations")
                                        && method.equalsIgnoreCase("POST")) {

                                handleCreateReservation(exchange);

                        } else if (path.matches("/api/reservations/[^/]+/cancel")
                                        && method.equalsIgnoreCase("POST")) {

                                handleCancel(exchange);

                        } else if (path.matches("/api/reservations/[^/]+/collect")
                                        && method.equalsIgnoreCase("POST")) {

                                handleCollect(exchange);

                        } else {

                                sendError(exchange, 404,
                                                "NOT_FOUND", "Endpoint not found.");
                        }
                } catch (InvalidSessionException e) {

                        sendError(exchange, 401,
                                        "INVALID_SESSION", e.getMessage());

                } catch (InvalidQuantityException e) {

                        sendError(exchange, 400,
                                        "INVALID_QUANTITY", e.getMessage());

                } catch (InsufficientStockException e) {

                        sendError(exchange, 409,
                                        "INSUFFICIENT_STOCK", e.getMessage());

                } catch (StorageFullException e) {

                        sendError(exchange, 409,
                                        "STORAGE_FULL", e.getMessage());

                } catch (InvalidReservationException e) {

                        sendError(exchange, 409,
                                        "INVALID_RESERVATION", e.getMessage());

                } catch (IllegalArgumentException e) {

                        sendError(exchange, 400,
                                        "INVALID_INPUT", e.getMessage());

                } catch (IOException e) {

                        e.printStackTrace();

                        sendError(exchange, 500,
                                        "INTERNAL_ERROR",
                                        "Unable to complete the request.");

                } catch (Exception e) {

                        e.printStackTrace();

                        sendError(exchange, 500,
                                        "INTERNAL_ERROR",
                                        "Internal server error.");
                }
        }

        // Get reservations belonging to the current user
        private void handleGetReservations(HttpExchange exchange)
                        throws IOException, InvalidSessionException {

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

        // Create a new food reservation
        private void handleCreateReservation(HttpExchange exchange)
                        throws IOException,
                        InvalidSessionException,
                        InvalidReservationException,
                        InvalidQuantityException,
                        InsufficientStockException,
                        StorageFullException {

                // 1. Authenticate current user
                User user = getAuthenticatedUser(exchange);

                // 2. Only students can reserve food
                if (!user.getRole().equals("STUDENT")) {

                        sendError(exchange, 403,
                                        "FORBIDDEN",
                                        "Only students can reserve food.");

                        return;
                }

                // 3. Read and validate JSON request
                JsonObject body = readJson(exchange);

                String foodId = getFoodId(body);

                int quantity = getQuantity(body);

                // 4. Create reservation through Java service
                Reservation reservation = reservationService.reserve(
                                user, foodId, quantity);

                // 5. Prepare JSON response
                JsonObject response = new JsonObject();

                response.add("data", toJson(reservation));

                // 6. Return successful creation response
                sendResponse(exchange, 201, response);
        }

        // Cancel an existing reservation
        private void handleCancel(HttpExchange exchange)
                        throws IOException,
                        InvalidSessionException,
                        InvalidReservationException {

                // 1. Authenticate current user
                User user = getAuthenticatedUser(exchange);

                // 2. Only students can cancel reservations
                if (!user.getRole().equals("STUDENT")) {

                        sendError(exchange, 403,
                                        "FORBIDDEN",
                                        "Only students can cancel reservations.");

                        return;
                }

                // 3. Extract reservation ID from URL
                String path = exchange.getRequestURI().getPath();

                String[] parts = path.split("/");

                String reservationId = parts[3];

                // 4. Find reservation
                Reservation reservation = reservationService.findById(reservationId);

                // 5. Check reservation ownership
                if (reservation == null
                                || !reservation.getStudentId()
                                                .equals(user.getUserId())) {

                        sendError(exchange, 404,
                                        "NOT_FOUND",
                                        "Reservation not found.");

                        return;
                }

                // 6. Cancel through Java service
                Reservation cancelled = reservationService.cancel(user, reservationId);

                // 7. Prepare JSON response
                JsonObject response = new JsonObject();

                response.add("data", toJson(cancelled));

                // 8. Return successful cancellation response
                sendResponse(exchange, 200, response);
        }

        // Confirm food collection
        private void handleCollect(HttpExchange exchange)
                        throws IOException, InvalidSessionException,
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
                        throws InvalidSessionException {

                String authHeader = exchange.getRequestHeaders()
                                .getFirst("Authorization");

                if (authHeader == null
                                || !authHeader.startsWith("Bearer ")) {

                        throw new InvalidSessionException(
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

                // Food information
                try {

                        FoodItem food = foodService.findById(
                                        reservation.getFoodId());

                        result.addProperty(
                                        "foodName",
                                        food.getFoodName());

                        result.addProperty(
                                        "category",
                                        food.getCategory());

                        if (imageService.hasImage(food.getFoodId())) {

                                result.addProperty(
                                                "imageUrl",
                                                "/api/food-images/" + food.getFoodId());

                        } else {

                                result.add("imageUrl", JsonNull.INSTANCE);
                        }

                } catch (InvalidFoodException e) {

                        result.addProperty(
                                        "foodName",
                                        "Unavailable Food");

                        result.addProperty("category", "");

                        result.add("imageUrl", JsonNull.INSTANCE);
                }

                // Cafeteria information
                User owner = userService.findById(
                                reservation.getCafeteriaId());

                if (owner instanceof Cafeteria cafeteria) {

                        result.addProperty(
                                        "cafeteriaName",
                                        cafeteria.getCafeteriaName());

                        result.addProperty(
                                        "location",
                                        cafeteria.getLocation());

                } else {

                        result.addProperty(
                                        "cafeteriaName",
                                        "Unavailable Cafeteria");

                        result.addProperty("location", "");
                }

                // Student information
                User student = userService.findById(
                                reservation.getStudentId());

                result.addProperty(
                                "studentName",
                                student == null
                                                ? "Unavailable Student"
                                                : student.getName());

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

                exchange.getResponseHeaders().set(
                                "Cache-Control", "no-store");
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

        private void handleGetReservationOverview(HttpExchange exchange)
                        throws IOException, InvalidSessionException {

                User user = getAuthenticatedUser(exchange);

                if (!user.getRole().equals("STUDENT")
                                && !user.getRole().equals("CAFETERIA")) {

                        sendError(exchange, 403,
                                        "FORBIDDEN",
                                        "Only students and cafeterias can access this overview.");
                        return;
                }

                reservationService.expireDue();

                Reservation[] reservations = reservationService.listFor(user);

                int activeOrders = 0;

                Reservation nextCollection = null;

                LocalDate today = LocalDate.now();
                LocalDate firstDay = today.minusDays(6);

                long[] weeklyMeals = new long[7];

                // Calculate student statistics
                for (int i = 0; i < reservations.length; i++) {

                        Reservation r = reservations[i];

                        // Active orders and nearest collection
                        if (r.getStatus() == ReservationStatus.RESERVED) {

                                activeOrders++;

                                if (nextCollection == null
                                                || r.getCollectionDeadline().isBefore(
                                                                nextCollection.getCollectionDeadline())) {

                                        nextCollection = r;
                                }
                        }

                        // Meals collected during the last seven days
                        if (r.getStatus() == ReservationStatus.COLLECTED
                                        && r.getCollectedAt() != null) {

                                LocalDate collectedDate = r.getCollectedAt().toLocalDate();

                                long dayIndex = ChronoUnit.DAYS.between(
                                                firstDay, collectedDate);

                                if (dayIndex >= 0 && dayIndex < 7) {
                                        weeklyMeals[(int) dayIndex] += r.getQuantity();
                                }
                        }
                }

                // Sort reservations from newest to oldest
                // Insertion sort using a plain Java array
                for (int i = 1; i < reservations.length; i++) {

                        Reservation current = reservations[i];

                        int j = i - 1;

                        while (j >= 0
                                        && reservations[j].getReservedAt()
                                                        .isBefore(current.getReservedAt())) {

                                reservations[j + 1] = reservations[j];
                                j--;
                        }

                        reservations[j + 1] = current;
                }

                // Prepare weekly chart data
                JsonArray weekly = new JsonArray();

                for (int i = 0; i < 7; i++) {

                        JsonObject day = new JsonObject();

                        day.addProperty(
                                        "date",
                                        firstDay.plusDays(i).toString());

                        day.addProperty(
                                        "mealsRescued",
                                        weeklyMeals[i]);

                        weekly.add(day);
                }

                // Latest five reservations
                JsonArray recent = new JsonArray();

                for (int i = 0; i < Math.min(5, reservations.length); i++) {

                        recent.add(toJson(reservations[i]));
                }

                JsonObject data = new JsonObject();

                data.addProperty("activeOrders", activeOrders);

                data.add("weekly", weekly);

                data.add("recentReservations", recent);

                if (nextCollection == null) {
                        data.add("nextCollection", JsonNull.INSTANCE);
                } else {
                        data.add("nextCollection", toJson(nextCollection));
                }

                JsonObject response = new JsonObject();

                response.add("data", data);

                sendResponse(exchange, 200, response);
        }

        private void handleReservationHistory(
                        HttpExchange exchange)
                        throws IOException, InvalidSessionException {

                User user = getAuthenticatedUser(exchange);

                if (!user.getRole().equals("STUDENT")
                                && !user.getRole().equals("CAFETERIA")) {

                        sendError(exchange, 403,
                                        "FORBIDDEN",
                                        "Access denied.");

                        return;
                }

                reservationService.expireDue();

                Reservation[] reservations = reservationService.listFor(user);

                String search = "";
                String statusFilter = "ALL";

                String rawQuery = exchange.getRequestURI().getRawQuery();

                if (rawQuery != null) {

                        for (String parameter : rawQuery.split("&")) {

                                String[] parts = parameter.split("=", 2);

                                String key = java.net.URLDecoder.decode(
                                                parts[0], StandardCharsets.UTF_8);

                                String value = parts.length > 1
                                                ? java.net.URLDecoder.decode(
                                                                parts[1], StandardCharsets.UTF_8)
                                                : "";

                                if (key.equals("query")) {

                                        search = value.trim().toLowerCase(
                                                        java.util.Locale.ROOT);

                                } else if (key.equals("status")) {

                                        statusFilter = value;
                                }
                        }
                }

                int reservedCount = 0;
                int collectedCount = 0;
                int cancelledCount = 0;
                int expiredCount = 0;

                long collectedPortions = 0;
                long moneySavedCents = 0;

                // Sort newest orders first using insertion sort
                for (int i = 1; i < reservations.length; i++) {

                        Reservation current = reservations[i];
                        int j = i - 1;

                        while (j >= 0
                                        && reservations[j].getReservedAt()
                                                        .isBefore(current.getReservedAt())) {

                                reservations[j + 1] = reservations[j];
                                j--;
                        }

                        reservations[j + 1] = current;
                }

                JsonArray filtered = new JsonArray();

                for (int i = 0; i < reservations.length; i++) {

                        Reservation r = reservations[i];

                        switch (r.getStatus()) {

                                case RESERVED:
                                        reservedCount++;
                                        break;

                                case COLLECTED:
                                        collectedCount++;
                                        collectedPortions += r.getQuantity();

                                        moneySavedCents += r.calculateMoneySavedCents();
                                        break;

                                case CANCELLED:
                                        cancelledCount++;
                                        break;

                                case EXPIRED:
                                        expiredCount++;
                                        break;
                        }

                        JsonObject json = toJson(r);

                        boolean matchesStatus = statusFilter.equalsIgnoreCase("ALL")
                                        || r.getStatus().name()
                                                        .equalsIgnoreCase(statusFilter);

                        boolean matchesSearch = search.isEmpty()
                                        || json.get("foodName").getAsString()
                                                        .toLowerCase(java.util.Locale.ROOT)
                                                        .contains(search)
                                        || json.get("cafeteriaName").getAsString()
                                                        .toLowerCase(java.util.Locale.ROOT)
                                                        .contains(search)
                                        || r.getReservationId()
                                                        .toLowerCase(java.util.Locale.ROOT)
                                                        .contains(search);

                        if (user.getRole().equals("CAFETERIA")) {

                                matchesSearch = matchesSearch
                                                || json.get("studentName").getAsString()
                                                                .toLowerCase(java.util.Locale.ROOT)
                                                                .contains(search);
                        }

                        if (matchesStatus && matchesSearch) {
                                filtered.add(json);
                        }
                }

                JsonObject data = new JsonObject();

                data.addProperty(
                                "totalReservations",
                                reservations.length);

                data.addProperty("reservedCount", reservedCount);
                data.addProperty("collectedCount", collectedCount);
                data.addProperty("cancelledCount", cancelledCount);
                data.addProperty("expiredCount", expiredCount);

                data.addProperty(
                                "collectedPortions",
                                collectedPortions);

                data.addProperty(
                                "moneySavedCents",
                                moneySavedCents);

                data.add("reservations", filtered);

                data.addProperty(
                                "orderVersion",
                                orderSeenService.getCurrentVersion(user));

                JsonObject response = new JsonObject();

                response.add("data", data);

                sendResponse(exchange, 200, response);
        }
}