
package api;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import service.UserService;
import service.NotificationService;

import model.User;
import model.Notification;

import exception.InvalidSessionException;
import exception.InvalidReservationException;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class NotificationHandler implements HttpHandler {

        private final UserService userService;
        private final NotificationService notificationService;
        private final Gson gson = new GsonBuilder()
                        .serializeNulls()
                        .setStrictness(Strictness.STRICT)
                        .create();

        public NotificationHandler(
                        UserService userService,
                        NotificationService notificationService) {

                this.userService = userService;
                this.notificationService = notificationService;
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

                        if (path.equals("/api/notifications")
                                        && method.equalsIgnoreCase("GET")) {

                                handleGetNotifications(exchange);

                        } else if (path.matches("/api/notifications/[^/]+/read")
                                        && method.equalsIgnoreCase("PATCH")) {

                                handleMarkRead(exchange);

                        } else {

                                sendError(exchange, 404,
                                                "NOT_FOUND", "Endpoint not found.");
                        }

                } catch (InvalidSessionException e) {

                        sendError(exchange, 401,
                                        "INVALID_SESSION", e.getMessage());

                } catch (InvalidReservationException e) {

                        sendError(exchange, 404,
                                        "NOT_FOUND", "Notification not found.");

                } catch (IllegalArgumentException e) {

                        sendError(exchange, 400,
                                        "INVALID_INPUT", e.getMessage());

                } catch (Exception e) {

                        e.printStackTrace();

                        sendError(exchange, 500,
                                        "INTERNAL_ERROR", "Internal server error.");
                }
        }

        // Get all notifications belonging to the current user
        private void handleGetNotifications(HttpExchange exchange)
                        throws IOException, InvalidSessionException {

                User user = getAuthenticatedUser(exchange);

                Notification[] notifications = notificationService.listFor(user);

                JsonArray result = new JsonArray();

                for (int i = 0; i < notifications.length; i++) {
                        result.add(toJson(notifications[i]));
                }

                JsonObject response = new JsonObject();
                response.add("data", result);

                sendResponse(exchange, 200, response);
        }

        // Mark a notification as read
        private void handleMarkRead(HttpExchange exchange)
                        throws IOException, InvalidSessionException,
                        InvalidReservationException {

                User user = getAuthenticatedUser(exchange);

                String path = exchange.getRequestURI().getPath();
                String[] parts = path.split("/");

                String notificationId = parts[3];

                notificationService.markRead(user, notificationId);

                Notification[] notifications = notificationService.listFor(user);

                for (int i = 0; i < notifications.length; i++) {

                        if (notifications[i].getNotificationId()
                                        .equals(notificationId)) {

                                JsonObject response = new JsonObject();

                                response.add("data", toJson(notifications[i]));

                                sendResponse(exchange, 200, response);
                                return;
                        }
                }

                throw new InvalidReservationException(
                                "Notification not found.");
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

        // Convert a Notification object into JSON
        private JsonObject toJson(Notification notification) {

                JsonObject result = new JsonObject();

                result.addProperty("notificationId",
                                notification.getNotificationId());

                result.addProperty("userId",
                                notification.getUserId());

                result.addProperty("message",
                                notification.getMessage());

                result.addProperty("createdAt",
                                notification.getCreatedAt().toString());

                result.addProperty("read",
                                notification.isRead());

                return result;
        }

        // Allow frontend requests
        private void addCorsHeaders(HttpExchange exchange) {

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
                                "Content-Type",
                                "application/json; charset=UTF-8");

                exchange.getResponseHeaders().set(
                                "Cache-Control", "no-store");
        }

        // Send an error response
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

        // Send a JSON response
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
