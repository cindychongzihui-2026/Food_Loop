import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.io.OutputStream;

public class Main {

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(
                new InetSocketAddress("localhost", 8080), 0);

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

        server.start();

        System.out.println(
            "FoodLoop backend running on port 8080");
    }
}
