package api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import service.FoodImageService;
import service.FoodService;
import service.UserService;

import model.FoodItem;
import model.User;
import model.Cafeteria;

import exception.InvalidSessionException;
import exception.InvalidFoodException;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class FoodImageHandler implements HttpHandler {

    private static final int MAX_IMAGE_SIZE = 5 * 1024 * 1024;

    private final FoodImageService imageService;
    private final FoodService foodService;
    private final UserService userService;

    private final Gson gson = new Gson();

    public FoodImageHandler(
            FoodImageService imageService,
            FoodService foodService,
            UserService userService) {

        this.imageService = imageService;
        this.foodService = foodService;
        this.userService = userService;
    }

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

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
                "Cache-Control", "no-store");

        exchange.getResponseHeaders().set(
                "X-Content-Type-Options", "nosniff");

        String method = exchange.getRequestMethod();

        if (method.equalsIgnoreCase("OPTIONS")) {

            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        try {

            String path = exchange.getRequestURI().getPath();

            String prefix = "/api/food-images/";

            if (!path.startsWith(prefix)) {

                sendError(exchange, 404,
                        "NOT_FOUND",
                        "Image endpoint not found.");

                return;
            }

            String foodId = path.substring(prefix.length());

            if (foodId.isBlank()
                    || !foodId.matches("[a-zA-Z0-9-]{1,80}")) {

                sendError(exchange, 400,
                        "INVALID_FOOD_ID",
                        "Invalid food ID.");

                return;
            }

            if (method.equalsIgnoreCase("GET")) {

                handleGetImage(exchange, foodId);

            } else if (method.equalsIgnoreCase("POST")) {

                handleUpload(exchange, foodId);

            } else {

                sendError(exchange, 405,
                        "METHOD_NOT_ALLOWED",
                        "Method not allowed.");
            }

        } catch (InvalidSessionException e) {

            sendError(exchange, 401,
                    "INVALID_SESSION", e.getMessage());

        } catch (InvalidFoodException e) {

            sendError(exchange, 404,
                    "FOOD_NOT_FOUND", e.getMessage());

        } catch (IllegalArgumentException e) {

            sendError(exchange, 400,
                    "INVALID_IMAGE", e.getMessage());

        } catch (IOException e) {

            sendError(exchange, 500,
                    "STORAGE_ERROR",
                    "Unable to process image.");

        } finally {

            exchange.close();
        }
    }

    private void handleUpload(
            HttpExchange exchange,
            String foodId)
            throws IOException, InvalidSessionException {

        User actor = authenticate(exchange);

        if (!(actor instanceof Cafeteria)) {

            sendError(exchange, 403,
                    "FORBIDDEN",
                    "Only cafeteria accounts can upload food images.");

            return;
        }

        FoodItem food = foodService.findById(foodId);

        if (!food.getCafeteriaId().equals(actor.getUserId())) {

            sendError(exchange, 403,
                    "FORBIDDEN",
                    "You cannot modify another cafeteria's food.");

            return;
        }

        if (!food.isActive()) {

            sendError(exchange, 409,
                    "INACTIVE_FOOD",
                    "Cannot modify an inactive food listing.");

            return;
        }

        byte[] image = exchange.getRequestBody()
                .readNBytes(MAX_IMAGE_SIZE + 1);

        if (image.length > MAX_IMAGE_SIZE) {

            sendError(exchange, 413,
                    "IMAGE_TOO_LARGE",
                    "Image size cannot exceed 5 MB.");

            return;
        }

        imageService.saveImage(foodId, image);

        JsonObject data = new JsonObject();

        data.addProperty(
                "imageUrl",
                "/api/food-images/" + foodId);

        JsonObject response = new JsonObject();

        response.add("data", data);

        sendJson(exchange, 200, response);
    }

    private void handleGetImage(
            HttpExchange exchange,
            String foodId) throws IOException {

        // Ensure that the image belongs to an existing food.
        foodService.findById(foodId);

        byte[] image = imageService.readImage(foodId);

        if (image == null) {

            sendError(exchange, 404,
                    "IMAGE_NOT_FOUND",
                    "Food image not found.");

            return;
        }

        String contentType = imageService.detectImageType(image);

        exchange.getResponseHeaders().set(
                "Content-Type", contentType);

        exchange.sendResponseHeaders(200, image.length);

        try (OutputStream output = exchange.getResponseBody()) {

            output.write(image);
        }
    }

    private User authenticate(HttpExchange exchange)
            throws InvalidSessionException {

        String authorization = exchange.getRequestHeaders()
                .getFirst("Authorization");

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {

            throw new InvalidSessionException(
                    "Missing or invalid authorization token.");
        }

        return userService.authenticate(
                authorization.substring(7).trim());
    }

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

        sendJson(exchange, status, response);
    }

    private void sendJson(
            HttpExchange exchange,
            int status,
            JsonObject response) throws IOException {

        byte[] data = gson.toJson(response)
                .getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8");

        exchange.sendResponseHeaders(status, data.length);

        try (OutputStream output = exchange.getResponseBody()) {

            output.write(data);
        }
    }
}