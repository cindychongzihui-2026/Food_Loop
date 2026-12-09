package api;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonElement;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import exception.InvalidSessionException;
import exception.InvalidWasteRecordException;
import model.User;
import model.WasteRecord;
import service.UserService;
import service.WasteHistoryService;
import java.net.URLDecoder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Handles food waste record operations. */
public class WasteHandler implements HttpHandler {
    private final UserService users;
    private final ImpactAPI impact;
    private final WasteHistoryService wasteHistoryService = new WasteHistoryService();
    private final Gson gson = new com.google.gson.GsonBuilder().setStrictness(com.google.gson.Strictness.STRICT)
            .serializeNulls().create();

    public WasteHandler(UserService users, ImpactAPI impact) {
        this.users = users;
        this.impact = impact;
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

            boolean isOverview = "/api/waste/overview".equals(path);

            if (!"/api/waste".equals(path) && !isOverview) {

                error(exchange, 404,
                        "NOT_FOUND", "Endpoint not found.");

                return;
            }

            String method = exchange.getRequestMethod();
            if ("OPTIONS".equals(method)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            try {
                String authorization = exchange.getRequestHeaders().getFirst("Authorization");
                if (authorization == null || !authorization.startsWith("Bearer ")) {
                    throw new InvalidSessionException("Sign in first.");
                }

                User actor = users.authenticate(authorization.substring(7).trim());
                JsonObject response = new JsonObject();

                if (isOverview) {

                    if (!"GET".equals(method)) {

                        error(exchange, 405,
                                "METHOD_NOT_ALLOWED", "Use GET.");

                        return;
                    }

                    String rawQuery = exchange.getRequestURI().getRawQuery();

                    String search = readParameter(rawQuery, "query", "");

                    String category = readParameter(rawQuery, "category", "ALL");

                    WasteHistoryService.Overview overview = wasteHistoryService.generate(
                            impact.listWaste(actor),
                            search,
                            category);

                    response.add("data", overviewToJson(overview));

                    send(exchange, 200, response);

                    return;
                }

                switch (method) {
                    case "GET" -> {
                        JsonArray records = new JsonArray();
                        for (WasteRecord record : impact.listWaste(actor)) {
                            records.add(toJson(record));
                        }
                        response.add("data", records);
                        send(exchange, 200, response);
                    }
                    case "POST" -> {
                        byte[] body = exchange.getRequestBody().readNBytes(8193);
                        if (body.length > 8192) {
                            error(exchange, 413, "REQUEST_TOO_LARGE", "Waste record is too large.");
                            return;
                        }

                        JsonObject json = gson.fromJson(
                                new String(body, StandardCharsets.UTF_8),
                                JsonObject.class);

                        validateFieldTypes(json);

                        WasteInput input = gson.fromJson(
                                json, WasteInput.class);
                        if (input == null || input.leftoverQuantity() == null || input.wasteKg() == null) {
                            throw new InvalidWasteRecordException("Portions and waste weight are required.");
                        }

                        WasteRecord saved = impact.createWaste(actor, input.date(),
                                input.foodCategory(), input.leftoverQuantity(), input.wasteKg(),
                                input.reason());
                        response.add("data", toJson(saved));
                        send(exchange, 201, response);
                    }
                    default -> error(exchange, 405, "METHOD_NOT_ALLOWED", "Use GET or POST.");
                }
            } catch (InvalidSessionException e) {
                error(exchange, 401, "INVALID_SESSION", e.getMessage());
            } catch (SecurityException e) {
                error(exchange, 403, "FORBIDDEN", e.getMessage());
            } catch (InvalidWasteRecordException e) {
                error(exchange, 400, "INVALID_WASTE", e.getMessage());
            } catch (JsonParseException | NumberFormatException e) {
                error(exchange, 400, "INVALID_JSON", "Enter valid waste record details.");
            } catch (exception.StorageFullException e) {
                error(exchange, 409, "STORAGE_FULL", "Waste record storage is full.");
            } catch (IllegalArgumentException e) {

                error(exchange, 400,
                        "INVALID_INPUT",
                        "Invalid request parameters.");
            } catch (IOException e) {
                error(exchange, 500, "STORAGE_ERROR", "Could not save or read waste records.");
            }
        }
    }

    private void validateFieldTypes(JsonObject json) {

        if (json == null) {
            throw new JsonParseException(
                    "Waste record must be a JSON object.");
        }

        validateStringField(json, "date");
        validateStringField(json, "foodCategory");
        validateStringField(json, "reason");

        validateIntegerField(json, "leftoverQuantity");
        validateNumberField(json, "wasteKg");
    }

    private void validateStringField(
            JsonObject json, String field) {

        JsonElement value = json.get(field);

        if (value == null || value.isJsonNull()) {
            return;
        }

        if (!value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isString()) {

            throw new JsonParseException(
                    field + " must be a string.");
        }
    }

    private void validateNumberField(
            JsonObject json, String field) {

        JsonElement value = json.get(field);

        if (value == null || value.isJsonNull()) {
            return;
        }

        if (!value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isNumber()) {

            throw new JsonParseException(
                    field + " must be a number.");
        }
    }

    private void validateIntegerField(
            JsonObject json, String field) {

        validateNumberField(json, field);

        JsonElement value = json.get(field);

        if (value == null || value.isJsonNull()) {
            return;
        }

        try {
            value.getAsBigDecimal().intValueExact();

        } catch (ArithmeticException | NumberFormatException e) {
            throw new JsonParseException(
                    field + " must be a valid integer.");
        }
    }

    private JsonObject toJson(WasteRecord record) {
        JsonObject json = new JsonObject();
        json.addProperty("recordId", record.getRecordId());
        json.addProperty("cafeteriaId", record.getCafeteriaId());
        json.addProperty("date", record.getDate().toString());
        json.addProperty("foodCategory", record.getFoodCategory());
        json.addProperty("leftoverQuantity", record.getLeftoverQuantity());
        json.addProperty("wasteKg", record.getWasteKg());
        json.addProperty("reason", record.getReason());
        return json;
    }

    private void error(HttpExchange exchange, int status, String code, String message)
            throws IOException {
        JsonObject details = new JsonObject();
        details.addProperty("code", code);
        details.addProperty("message", message);
        JsonObject response = new JsonObject();
        response.add("error", details);
        send(exchange, status, response);
    }

    private void send(HttpExchange exchange, int status, JsonObject response) throws IOException {
        byte[] bytes = gson.toJson(response).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private record WasteInput(String date, String foodCategory, Integer leftoverQuantity,
            Double wasteKg, String reason) {
    }

    private String readParameter(
            String rawQuery,
            String name,
            String defaultValue) {

        if (rawQuery == null || rawQuery.isBlank()) {

            return defaultValue;
        }

        String[] parameters = rawQuery.split("&");

        for (String parameter : parameters) {

            String[] parts = parameter.split("=", 2);

            String key = URLDecoder.decode(
                    parts[0], StandardCharsets.UTF_8);

            if (key.equals(name)) {

                return parts.length == 2
                        ? URLDecoder.decode(
                                parts[1],
                                StandardCharsets.UTF_8)
                        : "";
            }
        }

        return defaultValue;
    }

    private JsonObject overviewToJson(
            WasteHistoryService.Overview overview) {

        JsonObject json = new JsonObject();

        json.addProperty(
                "totalRecords", overview.totalRecords());

        json.addProperty(
                "totalPortions", overview.totalPortions());

        json.addProperty(
                "totalWasteKg", overview.totalWasteKg());

        json.addProperty(
                "filteredCount", overview.filteredCount());

        JsonArray categories = new JsonArray();

        for (String category : overview.categories()) {

            categories.add(category);
        }

        json.add("categories", categories);

        JsonArray records = new JsonArray();

        for (WasteRecord record : overview.records()) {

            records.add(toJson(record));
        }

        json.add("records", records);

        return json;
    }
}
