import com.sun.net.httpserver.HttpServer;

import api.ReservationHandler;
import api.AuthHandler;
import api.UserHandler;
import api.FoodAPI;

import service.UserService;
import service.FoodService;
import service.NotificationService;
import service.ReservationService;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.io.OutputStream;

public class Main {

    public static void main(String[] args) throws Exception {

        // 1. Initialize the HTTP server
        HttpServer server = HttpServer.create(
                new InetSocketAddress("localhost", 8080), 0);

        // 2. Initialize user service
        UserService userService = new UserService();

        // 3. Initialize food service
        FoodService foodService = new FoodService();

        // 4. Initialize notification service
        NotificationService notificationService =
                new NotificationService();

        notificationService.load();

        // 5. Initialize reservation service
        ReservationService reservationService =
                new ReservationService(
                        foodService,
                        notificationService);

        reservationService.load();

        // 6. Connect reservation API
        server.createContext(
                "/api/reservations",
                new ReservationHandler(
                        userService,
                        reservationService));

        // 7. Connect authentication API
        server.createContext(
               "/api/auth",
               new AuthHandler(userService));

        // 8. Connect user profile API
        server.createContext(
             "/api/users",
             new UserHandler(userService));

             // Food Management API
        server.createContext(
        "/api/foods",
        new FoodAPI(foodService, userService));

        server.createContext(
        "/api/cafeteria/foods",
        new FoodAPI(foodService, userService));

        // 7. Keep the existing hello API
        server.createContext("/api/hello", exchange -> {

            String response =
                "{\"message\":\"Hello from FoodLoop Java Backend!\"}";

            byte[] data = response.getBytes(
                    StandardCharsets.UTF_8);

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

        // 8. Start server
        server.start();

        System.out.println(
                "FoodLoop backend running on port 8080");
    }
}