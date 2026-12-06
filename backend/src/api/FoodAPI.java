package api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import service.FoodService;
import service.UserService;
import service.ReservationService;
import service.FoodImageService;

import model.FoodItem;
import model.User;
import model.Cafeteria;

import exception.InvalidSessionException;
import exception.InvalidFoodException;
import exception.StorageFullException;
import exception.ExpiredFoodException;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.net.URLDecoder;

public class FoodAPI implements HttpHandler {

        private final FoodService foodService;
        private final UserService userService;
        private final ReservationService reservationService;
        private final FoodImageService imageService;
        private final Gson gson = new GsonBuilder()
                        .serializeNulls()
                        .registerTypeAdapter(
                                        LocalDateTime.class,
                                        (JsonSerializer<LocalDateTime>) (value, type,
                                                        context) -> new JsonPrimitive(value.toString()))
                        .create();

        public FoodAPI(
                        FoodService foodService,
                        UserService userService,
                        ReservationService reservationService,
                        FoodImageService imageService) {

                this.foodService = foodService;
                this.userService = userService;
                this.reservationService = reservationService;
                this.imageService = imageService;
        }

        @Override
        public void handle(HttpExchange exchange)
                        throws IOException {

                addCorsHeaders(exchange);

                if (exchange.getRequestMethod()
                                .equalsIgnoreCase("OPTIONS")) {

                        exchange.sendResponseHeaders(204, -1);
                        exchange.close();
                        return;
                }

                try {
                        String path = exchange.getRequestURI().getPath();
                        String method = exchange.getRequestMethod();

                        if (path.equals("/api/foods")
                                        && method.equalsIgnoreCase("GET")) {

                                handleBrowseFoods(exchange);

                        } else if (path.equals("/api/foods")
                                        && method.equalsIgnoreCase("POST")) {

                                handleCreateFood(exchange);

                        } else if (path.equals("/api/cafeteria/foods")
                                        && method.equalsIgnoreCase("GET")) {

                                handleGetCafeteriaFoods(exchange);

                        } else if (path.equals("/api/cafeteria/foods/overview")
                                        && method.equalsIgnoreCase("GET")) {

                                handleCafeteriaOverview(exchange);

                        } else if (path.equals("/api/foods/cafeterias")
                                        && method.equalsIgnoreCase("GET")) {

                                handleCafeteriaOptions(exchange);

                        } else if (path.startsWith("/api/foods/")
                                        && method.equalsIgnoreCase("GET")) {

                                String foodId = path.substring("/api/foods/".length());

                                handleGetFood(exchange, foodId);

                        } else if (path.startsWith("/api/foods/")
                                        && method.equalsIgnoreCase("PATCH")) {

                                String foodId = path.substring("/api/foods/".length());

                                handleUpdateFood(exchange, foodId);

                        } else if (path.startsWith("/api/foods/")
                                        && method.equalsIgnoreCase("DELETE")) {

                                String foodId = path.substring("/api/foods/".length());

                                handleDeleteFood(exchange, foodId);

                        } else {

                                sendError(exchange, 404,
                                                "NOT_FOUND",
                                                "Endpoint not found.");
                        }

                } catch (InvalidSessionException e) {

                        sendError(exchange, 401,
                                        "INVALID_SESSION", e.getMessage());

                } catch (StorageFullException e) {

                        sendError(exchange, 409,
                                        "STORAGE_FULL", e.getMessage());

                } catch (ExpiredFoodException e) {

                        sendError(exchange, 409,
                                        "FOOD_EXPIRED", e.getMessage());

                } catch (InvalidFoodException e) {

                        sendError(exchange, 400,
                                        "INVALID_FOOD", e.getMessage());

                } catch (IllegalArgumentException e) {

                        sendError(exchange, 400,
                                        "INVALID_INPUT", e.getMessage());

                } catch (Exception e) {

                        e.printStackTrace();

                        sendError(exchange, 500,
                                        "INTERNAL_ERROR",
                                        "Internal server error.");
                }
        }

        // GET /api/foods
        private void handleBrowseFoods(HttpExchange exchange)
                        throws IOException {

                String queryString = exchange.getRequestURI().getRawQuery();

                String search = null;
                String category = null;
                String cafeteriaId = null;
                String sort = "deadlineAsc";

                long minPrice = 0;
                long maxPrice = Long.MAX_VALUE;

                if (queryString != null) {

                        String[] parameters = queryString.split("&");

                        for (String parameter : parameters) {

                                String[] parts = parameter.split("=", 2);

                                String key = URLDecoder.decode(
                                                parts[0], StandardCharsets.UTF_8);

                                String value = parts.length > 1
                                                ? URLDecoder.decode(
                                                                parts[1], StandardCharsets.UTF_8)
                                                : "";

                                switch (key) {

                                        case "query":
                                                search = value;
                                                break;

                                        case "category":
                                                category = value;
                                                break;

                                        case "cafeteriaId":
                                                cafeteriaId = value;
                                                break;

                                        case "sort":
                                                sort = value;
                                                break;

                                        case "minPriceCents":
                                                if (!value.isBlank()) {
                                                        minPrice = Long.parseLong(value);
                                                }
                                                break;

                                        case "maxPriceCents":
                                                if (!value.isBlank()) {
                                                        maxPrice = Long.parseLong(value);
                                                }
                                                break;

                                        default:
                                                break;
                                }
                        }
                }

                if (minPrice < 0 || maxPrice < minPrice) {

                        throw new IllegalArgumentException(
                                        "Invalid price range.");
                }

                FoodItem[] foods = foodService.browse(search, category, sort);

                FoodItem[] filtered = new FoodItem[foods.length];

                int count = 0;

                for (int i = 0; i < foods.length; i++) {

                        FoodItem food = foods[i];

                        User owner = userService.findById(
                                        food.getCafeteriaId());

                        if (!(owner instanceof Cafeteria)
                                        || !owner.isActive()) {
                                continue;
                        }

                        if (cafeteriaId != null
                                        && !cafeteriaId.isBlank()
                                        && !food.getCafeteriaId().equals(cafeteriaId)) {

                                continue;
                        }

                        long price = food.getDiscountedPriceCents();

                        if (price < minPrice || price > maxPrice) {
                                continue;
                        }

                        filtered[count] = food;
                        count++;
                }

                FoodItem[] result = new FoodItem[count];

                for (int i = 0; i < count; i++) {
                        result[i] = filtered[i];
                }

                sendSuccess(exchange, 200,
                                new DataResponse(toFoodJsonArray(result)));
        }

        // GET /api/foods/cafeterias
        private void handleCafeteriaOptions(
                        HttpExchange exchange) throws IOException {

                FoodItem[] foods = foodService.browse(
                                null, null, "deadlineAsc");

                JsonObject[] options = new JsonObject[foods.length];

                int count = 0;

                for (int i = 0; i < foods.length; i++) {

                        String cafeteriaId = foods[i].getCafeteriaId();

                        User owner = userService.findById(cafeteriaId);

                        if (!(owner instanceof Cafeteria cafeteria)
                                        || !owner.isActive()) {
                                continue;
                        }

                        boolean exists = false;

                        for (int j = 0; j < count; j++) {

                                if (options[j].get("id").getAsString()
                                                .equals(cafeteriaId)) {

                                        exists = true;
                                        break;
                                }
                        }

                        if (!exists) {

                                JsonObject option = new JsonObject();

                                option.addProperty("id", cafeteriaId);

                                option.addProperty(
                                                "name",
                                                cafeteria.getCafeteriaName());

                                options[count] = option;
                                count++;
                        }
                }

                JsonObject[] result = new JsonObject[count];

                for (int i = 0; i < count; i++) {
                        result[i] = options[i];
                }

                sendSuccess(exchange, 200,
                                new DataResponse(result));
        }

        // GET /api/foods/{foodId}
        private void handleGetFood(
                        HttpExchange exchange,
                        String foodId) throws IOException {

                if (foodId.isEmpty() || foodId.contains("/")) {
                        throw new IllegalArgumentException(
                                        "Invalid food ID.");
                }

                FoodItem food = foodService.findById(foodId);

                if (!food.isAvailable()) {

                        sendError(exchange, 404,
                                        "FOOD_NOT_AVAILABLE",
                                        "Food item is not available.");

                        return;
                }

                sendSuccess(exchange, 200,
                                new DataResponse(toFoodJson(food)));
        }

        // GET /api/cafeteria/foods
        private void handleGetCafeteriaFoods(
                        HttpExchange exchange)
                        throws IOException, InvalidSessionException {

                User actor = getAuthenticatedUser(exchange);

                if (!(actor instanceof Cafeteria)) {

                        sendError(exchange, 403,
                                        "FORBIDDEN",
                                        "Only cafeteria accounts can access this endpoint.");

                        return;
                }

                FoodItem[] foods = foodService.listOwned(actor);

                sendSuccess(exchange, 200,
                                new DataResponse(toFoodJsonArray(foods)));
        }

        // POST /api/foods
        private void handleCreateFood(HttpExchange exchange)
                        throws IOException, InvalidSessionException,
                        StorageFullException {

                User actor = getAuthenticatedUser(exchange);

                if (!(actor instanceof Cafeteria)) {

                        sendError(exchange, 403,
                                        "FORBIDDEN",
                                        "Only cafeteria accounts can create food listings.");

                        return;
                }

                JsonObject body = readJson(exchange);

                String foodName = getString(body, "foodName");
                String description = getString(body, "description");
                String category = getString(body, "category");

                long originalPriceCents = getLong(body, "originalPriceCents");

                long discountedPriceCents = getLong(body, "discountedPriceCents");

                int initialQuantity = getInt(body, "initialQuantity");

                String preparedAtText = getString(body, "preparedAt");

                String collectionDeadlineText = getString(body, "collectionDeadline");

                String allergens = getString(body, "allergens");
                String dietaryInfo = getString(body, "dietaryInfo");

                if (preparedAtText == null
                                || collectionDeadlineText == null) {

                        throw new IllegalArgumentException(
                                        "Preparation time and collection deadline are required.");
                }

                LocalDateTime preparedAt;
                LocalDateTime collectionDeadline;

                try {
                        preparedAt = LocalDateTime.parse(preparedAtText);
                        collectionDeadline = LocalDateTime.parse(collectionDeadlineText);

                } catch (DateTimeParseException e) {

                        throw new IllegalArgumentException(
                                        "Dates must use the format yyyy-MM-ddTHH:mm:ss.");
                }

                FoodItem food = new FoodItem(
                                "TEMP",
                                actor.getUserId(),
                                foodName,
                                description,
                                category,
                                originalPriceCents,
                                discountedPriceCents,
                                initialQuantity,
                                initialQuantity,
                                preparedAt,
                                collectionDeadline,
                                allergens,
                                dietaryInfo,
                                true);

                FoodItem createdFood = foodService.addFood(actor, food);

                sendSuccess(exchange, 201,
                                new DataResponse(toFoodJson(createdFood)));
        }

        // PATCH /api/foods/{foodId}
        private void handleUpdateFood(
                        HttpExchange exchange,
                        String foodId)
                        throws IOException, InvalidSessionException {

                if (foodId.isEmpty() || foodId.contains("/")) {
                        throw new IllegalArgumentException(
                                        "Invalid food ID.");
                }

                User actor = getAuthenticatedUser(exchange);

                if (!(actor instanceof Cafeteria)) {

                        sendError(exchange, 403,
                                        "FORBIDDEN",
                                        "Only cafeteria accounts can update food listings.");

                        return;
                }

                JsonObject body = readJson(exchange);

                FoodItem existingFood = foodService.findById(foodId);

                String foodName = getString(body, "foodName");

                String description = getString(body, "description");

                String category = getString(body, "category");

                long originalPriceCents = getLong(body, "originalPriceCents");

                long discountedPriceCents = getLong(body, "discountedPriceCents");

                String allergens = getString(body, "allergens");

                String dietaryInfo = getString(body, "dietaryInfo");

                FoodItem updatedFood = new FoodItem(
                                existingFood.getFoodId(),
                                actor.getUserId(),
                                foodName,
                                description,
                                category,
                                originalPriceCents,
                                discountedPriceCents,
                                existingFood.getInitialQuantity(),
                                existingFood.getAvailableQuantity(),
                                existingFood.getPreparedAt(),
                                existingFood.getCollectionDeadline(),
                                allergens,
                                dietaryInfo,
                                existingFood.isActive());

                FoodItem result = foodService.updateFood(
                                actor,
                                foodId,
                                updatedFood);

                sendSuccess(exchange, 200,
                                new DataResponse(toFoodJson(result)));
        }

        // DELETE /api/foods/{foodId}
        // Deactivates the food listing instead of permanently deleting it.
        private void handleDeleteFood(
                        HttpExchange exchange,
                        String foodId)
                        throws IOException, InvalidSessionException {

                if (foodId.isEmpty() || foodId.contains("/")) {
                        throw new IllegalArgumentException(
                                        "Invalid food ID.");
                }

                User actor = getAuthenticatedUser(exchange);

                if (!(actor instanceof Cafeteria)) {

                        sendError(exchange, 403,
                                        "FORBIDDEN",
                                        "Only cafeteria accounts can deactivate food listings.");

                        return;
                }

                synchronized (reservationService) {

                        FoodItem food = foodService.findById(foodId);

                        if (!food.getCafeteriaId().equals(actor.getUserId())) {

                                sendError(exchange, 403,
                                                "FORBIDDEN",
                                                "You cannot deactivate another cafeteria's food.");

                                return;
                        }

                        if (reservationService.hasPendingReservations(foodId)) {

                                sendError(exchange, 409,
                                                "PENDING_RESERVATIONS",
                                                "Cannot deactivate food with pending reservations.");

                                return;
                        }

                        foodService.deactivateFood(actor, foodId);
                }

                sendSuccess(exchange, 200,
                                new DataResponse(
                                                "Food listing deactivated successfully."));
        }

        // Authenticate using Bearer token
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

        // Read a String value from JSON
        private String getString(
                        JsonObject body,
                        String field) {

                if (!body.has(field)
                                || body.get(field).isJsonNull()) {

                        return null;
                }

                JsonElement value = body.get(field);

                if (!value.isJsonPrimitive()
                                || !value.getAsJsonPrimitive().isString()) {

                        throw new IllegalArgumentException(
                                        field + " must be a string.");
                }

                return value.getAsString();
        }

        // Read a long value from JSON
        private long getLong(
                        JsonObject body,
                        String field) {

                if (!body.has(field)
                                || !body.get(field).isJsonPrimitive()) {

                        throw new IllegalArgumentException(
                                        field + " must be a number.");
                }

                JsonPrimitive value = body.getAsJsonPrimitive(field);

                if (!value.isNumber()) {

                        throw new IllegalArgumentException(
                                        field + " must be a number.");
                }

                try {
                        return value.getAsBigDecimal().longValueExact();

                } catch (ArithmeticException e) {

                        throw new IllegalArgumentException(
                                        field + " must be a whole number.");
                }
        }

        // Read an int value from JSON
        private int getInt(
                        JsonObject body,
                        String field) {

                long value = getLong(body, field);

                if (value < Integer.MIN_VALUE
                                || value > Integer.MAX_VALUE) {

                        throw new IllegalArgumentException(
                                        field + " is outside the allowed range.");
                }

                return (int) value;
        }

        // CORS configuration
        private void addCorsHeaders(HttpExchange exchange) {

                exchange.getResponseHeaders().set(
                                "Access-Control-Allow-Origin",
                                "http://localhost:5173");

                exchange.getResponseHeaders().set(
                                "Access-Control-Allow-Methods",
                                "GET, POST, PATCH, DELETE, OPTIONS");

                exchange.getResponseHeaders().set(
                                "Access-Control-Allow-Headers",
                                "Content-Type, Authorization");

                exchange.getResponseHeaders().set(
                                "Content-Type",
                                "application/json; charset=UTF-8");

                exchange.getResponseHeaders().set(
                                "Cache-Control",
                                "no-store");
        }

        // Send successful response
        private void sendSuccess(
                        HttpExchange exchange,
                        int status,
                        Object response) throws IOException {

                sendResponse(exchange, status, response);
        }

        // Send error response
        private void sendError(
                        HttpExchange exchange,
                        int status,
                        String code,
                        String message) throws IOException {

                sendResponse(exchange, status,
                                new ErrorResponse(
                                                new ErrorDetails(code, message)));
        }

        // Convert response into JSON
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

        // Successful response structure
        private static class DataResponse {

                Object data;

                DataResponse(Object data) {
                        this.data = data;
                }
        }

        // Error response structure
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

        private JsonObject toFoodJson(FoodItem food) {

                JsonObject json = gson.toJsonTree(food)
                                .getAsJsonObject();

                User owner = userService.findById(
                                food.getCafeteriaId());

                if (owner instanceof Cafeteria cafeteria) {
                        json.addProperty(
                                        "cafeteriaName",
                                        cafeteria.getCafeteriaName());

                        json.addProperty(
                                        "location",
                                        cafeteria.getLocation());
                } else {
                        json.addProperty("cafeteriaName", "Campus Cafeteria");
                        json.addProperty("location", "");
                }

                long original = food.getOriginalPriceCents();
                long discounted = food.getDiscountedPriceCents();

                int discountPercentage = 0;

                if (original > 0) {
                        discountPercentage = (int) Math.round(
                                        (original - discounted)
                                                        * 100.0 / original);
                }

                json.addProperty(
                                "discountPercentage",
                                discountPercentage);

                String status;

                if (!food.isActive()) {
                        status = "INACTIVE";
                } else if (food.isExpired()) {
                        status = "EXPIRED";
                } else if (food.getAvailableQuantity() == 0) {
                        status = "SOLD_OUT";
                } else {
                        status = "ACTIVE";
                }

                json.addProperty("status", status);

                if (imageService.hasImage(food.getFoodId())) {

                        json.addProperty(
                                        "imageUrl",
                                        "/api/food-images/" + food.getFoodId());

                } else {

                        json.add(
                                        "imageUrl",
                                        com.google.gson.JsonNull.INSTANCE);
                }

                return json;
        }

        private JsonObject[] toFoodJsonArray(FoodItem[] foods) {

                JsonObject[] result = new JsonObject[foods.length];

                for (int i = 0; i < foods.length; i++) {
                        result[i] = toFoodJson(foods[i]);
                }

                return result;
        }

        private void handleCafeteriaOverview(HttpExchange exchange)
                        throws IOException, InvalidSessionException {

                User actor = getAuthenticatedUser(exchange);

                if (!(actor instanceof Cafeteria)) {

                        sendError(exchange, 403,
                                        "FORBIDDEN",
                                        "Only cafeteria accounts can view this page.");

                        return;
                }

                FoodItem[] foods = foodService.listOwned(actor);

                String search = "";
                String statusFilter = "";

                String rawQuery = exchange.getRequestURI().getRawQuery();

                if (rawQuery != null) {

                        String[] parameters = rawQuery.split("&");

                        for (String parameter : parameters) {

                                String[] parts = parameter.split("=", 2);

                                String key = URLDecoder.decode(
                                                parts[0], StandardCharsets.UTF_8);

                                String value = parts.length > 1
                                                ? URLDecoder.decode(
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

                int activeListings = 0;
                int soldOutListings = 0;
                int expiredListings = 0;
                int inactiveListings = 0;

                long availablePortions = 0;

                JsonObject[] filtered = new JsonObject[foods.length];
                int count = 0;

                for (int i = 0; i < foods.length; i++) {

                        FoodItem food = foods[i];

                        JsonObject json = toFoodJson(food);

                        String status = json.get("status").getAsString();

                        switch (status) {

                                case "ACTIVE":
                                        activeListings++;
                                        availablePortions += food.getAvailableQuantity();
                                        break;

                                case "SOLD_OUT":
                                        soldOutListings++;
                                        break;

                                case "EXPIRED":
                                        expiredListings++;
                                        break;

                                case "INACTIVE":
                                        inactiveListings++;
                                        break;
                        }

                        boolean matchesSearch = search.isEmpty()
                                        || food.getFoodName().toLowerCase(
                                                        java.util.Locale.ROOT).contains(search)
                                        || food.getDescription().toLowerCase(
                                                        java.util.Locale.ROOT).contains(search);

                        boolean matchesStatus = statusFilter.isEmpty()
                                        || status.equalsIgnoreCase(statusFilter);

                        if (matchesSearch && matchesStatus) {

                                filtered[count] = json;
                                count++;
                        }
                }

                JsonObject[] result = new JsonObject[count];

                for (int i = 0; i < count; i++) {
                        result[i] = filtered[i];
                }

                JsonObject data = new JsonObject();

                data.addProperty("totalListings", foods.length);
                data.addProperty("activeListings", activeListings);
                data.addProperty("soldOutListings", soldOutListings);
                data.addProperty("expiredListings", expiredListings);
                data.addProperty("inactiveListings", inactiveListings);
                data.addProperty("availablePortions", availablePortions);

                data.add("foods", gson.toJsonTree(result));

                sendSuccess(exchange, 200,
                                new DataResponse(data));
        }
}