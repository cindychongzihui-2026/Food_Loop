package api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import model.User;
import model.Notification;

import service.UserService;
import service.NotificationService;
import service.OrderSeenService;

import exception.InvalidSessionException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Handles navigation badge updates. */
public class NavigationBadgeHandler
        implements HttpHandler {

    private final UserService userService;
    private final NotificationService notificationService;
    private final OrderSeenService orderSeenService;

    private final Gson gson = new Gson();

    public NavigationBadgeHandler(
            UserService userService,
            NotificationService notificationService,
            OrderSeenService orderSeenService) {

        this.userService = userService;

        this.notificationService = notificationService;

        this.orderSeenService = orderSeenService;
    }

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin",
                "http://localhost:5173");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Methods",
                "GET, PATCH, OPTIONS");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Headers",
                "Content-Type, Authorization");

        exchange.getResponseHeaders().set(
                "Cache-Control", "no-store");

        if (exchange.getRequestMethod()
                .equalsIgnoreCase("OPTIONS")) {

            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        try {

            User actor = authenticate(exchange);

            if (!actor.getRole().equals("STUDENT")
                    && !actor.getRole().equals("CAFETERIA")) {

                sendError(exchange, 403,
                        "FORBIDDEN",
                        "Access denied.");

                return;
            }

            String path = exchange.getRequestURI().getPath();

            String method = exchange.getRequestMethod();

            if (path.equals("/api/navigation/badges")
                    && method.equalsIgnoreCase("GET")) {

                handleGetBadges(exchange, actor);

            } else if (path.equals("/api/navigation/orders-seen")
                    && method.equalsIgnoreCase("PATCH")) {

                handleOrdersSeen(exchange, actor);

            } else {

                sendError(exchange, 404,
                        "NOT_FOUND",
                        "Endpoint not found.");
            }

        } catch (InvalidSessionException e) {

            sendError(exchange, 401,
                    "INVALID_SESSION",
                    e.getMessage());

        } catch (IllegalArgumentException e) {

            sendError(exchange, 400,
                    "INVALID_INPUT",
                    e.getMessage());

        } catch (Exception e) {

            e.printStackTrace();

            sendError(exchange, 500,
                    "INTERNAL_ERROR",
                    "Unable to update navigation indicators.");

        } finally {

            exchange.close();
        }
    }

    private void handleGetBadges(
            HttpExchange exchange,
            User actor) throws IOException {

        Notification[] notifications = notificationService.listFor(actor);

        int unreadCount = 0;

        for (int i = 0; i < notifications.length; i++) {

            if (!notifications[i].isRead()) {
                unreadCount++;
            }
        }

        JsonObject data = new JsonObject();

        data.addProperty(
                "notificationCount",
                notifications.length);

        data.addProperty(
                "unreadNotificationCount",
                unreadCount);

        data.addProperty(
                "hasOrderUpdates",
                orderSeenService.hasUpdates(actor));

        sendSuccess(exchange, data);
    }

    private void handleOrdersSeen(
            HttpExchange exchange,
            User actor) throws IOException {

        byte[] body = exchange.getRequestBody()
                .readNBytes(1025);

        if (body.length > 1024) {

            throw new IllegalArgumentException(
                    "Request body is too large.");
        }

        JsonObject input;

        try {

            input = gson.fromJson(
                    new String(body, StandardCharsets.UTF_8),
                    JsonObject.class);

        } catch (com.google.gson.JsonParseException e) {

            throw new IllegalArgumentException(
                    "Invalid JSON request.");
        }

        if (input == null
                || !input.has("version")
                || !input.get("version").isJsonPrimitive()
                || !input.get("version")
                        .getAsJsonPrimitive().isString()) {

            throw new IllegalArgumentException(
                    "Order version is required.");
        }

        orderSeenService.markSeen(
                actor,
                input.get("version").getAsString());

        JsonObject data = new JsonObject();

        data.addProperty("success", true);

        sendSuccess(exchange, data);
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

    private void sendSuccess(
            HttpExchange exchange,
            JsonObject data) throws IOException {

        JsonObject response = new JsonObject();

        response.add("data", data);

        sendJson(exchange, 200, response);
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

        byte[] bytes = gson.toJson(response)
                .getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8");

        exchange.sendResponseHeaders(
                status,
                bytes.length);

        try (var output = exchange.getResponseBody()) {

            output.write(bytes);
        }
    }
}
