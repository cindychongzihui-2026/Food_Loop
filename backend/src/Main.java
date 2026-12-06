
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.io.OutputStream;

import service.UserService;
import service.FoodImageService;
import service.OrderSeenService;
import api.NavigationBadgeHandler;
import api.FoodImageHandler;
import api.AuthHandler;
import api.UserHandler;
import api.AdminHandler;
import api.ReservationHandler;
import api.FoodAPI;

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

                FoodImageService foodImageService = new FoodImageService();

                NotificationService notificationService = new NotificationService();
                notificationService.load();

                ReservationService reservationService = new ReservationService(foodService, notificationService);

                reservationService.load();
                reservationService.expireDue();
                OrderSeenService orderSeenService = new OrderSeenService(reservationService);
                service.ImpactService impactService = new service.ImpactService(reservationService);
                impactService.load();

                api.ImpactAPI impactAPI = new api.ImpactAPI(
                                impactService, new service.AIService(impactService));
                service.ReportService reportService = new service.ReportService(impactService);
                service.ReportAnalyticsService reportAnalyticsService = new service.ReportAnalyticsService(
                                reservationService,
                                impactService);

                server.createContext("/api/waste", new api.WasteHandler(userService, impactAPI));
                server.createContext("/api/reports", new api.ReportHandler(userService, reportService));
                server.createContext(
                                "/api/reports/analytics",
                                new api.ReportAnalyticsHandler(
                                                userService,
                                                reportAnalyticsService));

                api.ImpactReadHandler impactHandler = new api.ImpactReadHandler(userService, impactService, impactAPI);
                server.createContext("/api/impact", impactHandler);
                server.createContext("/api/ai/advice", impactHandler);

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

                server.createContext(
                                "/api/reservations",
                                new ReservationHandler(
                                                userService,
                                                reservationService,
                                                foodService,
                                                foodImageService,
                                                orderSeenService));
                // Food Management API
                FoodAPI foodAPI = new FoodAPI(
                                foodService,
                                userService,
                                reservationService,
                                foodImageService);

                server.createContext("/api/foods", foodAPI);

                server.createContext("/api/cafeteria/foods", foodAPI);

                // Food Image API
                server.createContext(
                                "/api/food-images",
                                new FoodImageHandler(
                                                foodImageService,
                                                foodService,
                                                userService));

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

                server.createContext(
                                "/api/navigation",
                                new NavigationBadgeHandler(
                                                userService,
                                                notificationService,
                                                orderSeenService));

                server.start();

                System.out.println(
                                "FoodLoop backend running on port 8080");
        }
}
