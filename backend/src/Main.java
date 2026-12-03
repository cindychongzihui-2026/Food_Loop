
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.io.OutputStream;

import service.UserService;
import api.AuthHandler;
import api.UserHandler;
import api.AdminHandler;
import api.ReservationHandler;

import service.NotificationService;
import api.NotificationHandler;
import service.ReservationService;
import service.FoodService;

public class Main {

        public static void main(String[] args) throws Exception {

                HttpServer server = HttpServer.create(
                                new InetSocketAddress("localhost", 8080), 0);

                // Initialize shared services
                UserService userService = new UserService();

                FoodService foodService = new FoodService();

                NotificationService notificationService = new NotificationService();
                notificationService.load();

                ReservationService reservationService = new ReservationService(foodService, notificationService);

                reservationService.load();
                reservationService.expireDue();

                // Authentication API
                server.createContext(
                                "/api/auth",
                                new AuthHandler(userService));

                // User API
                server.createContext(
                                "/api/users",
                                new UserHandler(userService));

                // Admin API
                server.createContext(
                                "/api/admin/users",
                                new AdminHandler(userService));

                // Notification API
                server.createContext(
                                "/api/notifications",
                                new NotificationHandler(
                                                userService,
                                                notificationService));

                server.createContext("/api/reservations",
                                new ReservationHandler(userService, reservationService));

                // Hello test API
                server.createContext("/api/hello", exchange -> {

                        String response = "{\"message\":\"Hello from FoodLoop Java Backend!\"}";

                        byte[] data = response.getBytes(StandardCharsets.UTF_8);

                        exchange.getResponseHeaders().set(
                                        "Content-Type", "application/json");

                        exchange.getResponseHeaders().set(
                                        "Access-Control-Allow-Origin",
                                        "http://localhost:5173");

                        exchange.sendResponseHeaders(200, data.length);

                        try (OutputStream os = exchange.getResponseBody()) {
                                os.write(data);
                        }
                });

                server.start();

                System.out.println(
                                "FoodLoop backend running on port 8080");
        }
}
