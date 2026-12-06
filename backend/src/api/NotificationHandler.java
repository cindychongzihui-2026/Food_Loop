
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

                        } else if (path.equals("/api/notifications/overview")
                                        && method.equalsIgnoreCase("GET")) {

                                handleNotificationOverview(exchange);

                        } else if (path.equals("/api/notifications/read-all")
                                        && method.equalsIgnoreCase("PATCH")) {

                                handleMarkAllRead(exchange);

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

                String message = notification.getMessage()
                                .toLowerCase(java.util.Locale.ROOT);

                String type = "GENERAL";
                String title = "FoodLoop Update";

                if (message.contains("has been cancelled")) {

                        type = "CANCELLED";
                        title = "Reservation Cancelled";

                } else if (message.contains("has been expired")
                                || message.contains("has expired")) {

                        type = "EXPIRED";
                        title = "Reservation Expired";

                } else if (message.contains("has been collected successfully")
                                || message.contains("collection confirmed")
                                || message.contains("collection successful")) {

                        type = "COLLECTED";
                        title = "Collection Successful";

                } else if (message.startsWith("a student has reserved")
                                || message.startsWith("a student has made a new reservation")) {

                        type = "RESERVATION";
                        title = "New Reservation";

                } else if (message.contains("has been created successfully")) {

                        type = "RESERVATION";
                        title = "Reservation Successful";

                } else if (message.contains("reminder")
                                || message.contains("deadline")) {

                        type = "REMINDER";
                        title = "Collection Reminder";

                } else if (message.contains("reservation")
                                || message.contains("reserved")) {

                        type = "RESERVATION";
                        title = "Reservation Update";
                }

                result.addProperty("type", type);
                result.addProperty("title", title);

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

        private void handleNotificationOverview(
                        HttpExchange exchange)
                        throws IOException, InvalidSessionException {

                User user = getAuthenticatedUser(exchange);

                Notification[] notifications = notificationService.listFor(user);

                String filter = "ALL";

                String query = exchange.getRequestURI().getRawQuery();

                if (query != null) {

                        for (String parameter : query.split("&")) {

                                String[] parts = parameter.split("=", 2);

                                if (parts.length == 2
                                                && parts[0].equals("filter")) {

                                        filter = java.net.URLDecoder.decode(
                                                        parts[1],
                                                        StandardCharsets.UTF_8);
                                }
                        }
                }

                if (!filter.equals("ALL")
                                && !filter.equals("UNREAD")) {

                        throw new IllegalArgumentException(
                                        "Invalid notification filter.");
                }

                // Sort newest notifications first
                for (int i = 1; i < notifications.length; i++) {

                        Notification current = notifications[i];

                        int j = i - 1;

                        while (j >= 0
                                        && notifications[j].getCreatedAt()
                                                        .isBefore(current.getCreatedAt())) {

                                notifications[j + 1] = notifications[j];
                                j--;
                        }

                        notifications[j + 1] = current;
                }

                int unreadCount = 0;

                JsonArray result = new JsonArray();

                for (int i = 0; i < notifications.length; i++) {

                        Notification n = notifications[i];

                        if (!n.isRead()) {
                                unreadCount++;
                        }

                        if (filter.equals("ALL") || !n.isRead()) {

                                result.add(toJson(n));
                        }
                }

                JsonObject data = new JsonObject();

                data.addProperty(
                                "totalCount",
                                notifications.length);

                data.addProperty(
                                "unreadCount",
                                unreadCount);

                data.add("notifications", result);

                JsonObject response = new JsonObject();

                response.add("data", data);

                sendResponse(exchange, 200, response);
        }

        private void handleMarkAllRead(
                        HttpExchange exchange)
                        throws IOException,
                        InvalidSessionException,
                        InvalidReservationException {

                User user = getAuthenticatedUser(exchange);

                int updatedCount = notificationService.markAllRead(user);

                JsonObject data = new JsonObject();

                data.addProperty(
                                "updatedCount",
                                updatedCount);

                JsonObject response = new JsonObject();

                response.add("data", data);

                sendResponse(exchange, 200, response);
        }
}
