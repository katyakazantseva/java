import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Random;
import java.util.UUID;

public class HttpServerApp {
    public static void main(String[] args) throws IOException {
        int port = 8090;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Регистрация путей
        server.createContext("/login", new LoginHandler());
        server.createContext("/image", new ImageHandler());
        server.createContext("/game", new GameHandler());
        server.createContext("/delete", new DeleteHandler());

        server.setExecutor(null);
        System.out.println("API Сервер запущен на порту " + port);
        server.start();
    }

    // Вспомогательный метод для отправки текстовых ответов
    private static void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        exchange.sendResponseHeaders(statusCode, response.getBytes(StandardCharsets.UTF_8).length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response.getBytes(StandardCharsets.UTF_8));
        }
    }

    // 1. LOGIN (GET): Возвращает JSON с токеном
    static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "Method Not Allowed. Use GET.");
                return;
            }

            String token = UUID.randomUUID().toString();
            String response = "{\"token\": \"" + token + "\"}";

            exchange.getResponseHeaders().set("Content-Type", "application/json");
            sendResponse(exchange, 200, response);
        }
    }

    // 2. IMAGE (GET): Возвращает изображение из ресурсов
    static class ImageHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            try (InputStream is = HttpServerApp.class.getResourceAsStream("/test.jpg")) {
                if (is == null) {
                    String response = "File not found in resources";
                    exchange.sendResponseHeaders(404, response.length());
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(response.getBytes());
                    }
                    return;
                }

                byte[] bytes = is.readAllBytes();
                exchange.getResponseHeaders().set("Content-Type", "image/jpeg");
                exchange.sendResponseHeaders(200, bytes.length);

                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            }
        }
    }

    // 3. GAME (POST): Игра "Камень-Ножницы-Бумага"
    static class GameHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "Method Not Allowed. Use POST.");
                return;
            }

            // Читаем тело запроса
            InputStream is = exchange.getRequestBody();
            String body = new String(is.readAllBytes(), StandardCharsets.UTF_8).toLowerCase();

            // Определяем выбор пользователя
            String userChoice = null;
            if (body.contains("rock")) userChoice = "rock";
            else if (body.contains("paper")) userChoice = "paper";
            else if (body.contains("scissors")) userChoice = "scissors";

            if (userChoice == null) {
                sendResponse(exchange, 400, 
                    "Invalid body. Send 'rock', 'paper' or 'scissors' in POST body.");
                return;
            }

            // Логика игры
            String[] options = {"rock", "paper", "scissors"};
            String serverChoice = options[new Random().nextInt(options.length)];
            String result = determineWinner(userChoice, serverChoice);

            String response = String.format(
                "{\"user\": \"%s\", \"server\": \"%s\", \"result\": \"%s\"}",
                userChoice, serverChoice, result
            );

            exchange.getResponseHeaders().set("Content-Type", "application/json");
            sendResponse(exchange, 200, response);
        }

        private String determineWinner(String user, String server) {
            if (user.equals(server)) return "Draw";
            if ((user.equals("rock") && server.equals("scissors")) ||
                (user.equals("scissors") && server.equals("paper")) ||
                (user.equals("paper") && server.equals("rock"))) {
                return "You Win";
            }
            return "You Lose";
        }
    }

    // 4. DELETE (GET или DELETE): Удаляет файл по query-параметру
    static class DeleteHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Получаем путь из ?path=...
            String query = exchange.getRequestURI().getQuery();
            if (query == null || !query.contains("path=")) {
                sendResponse(exchange, 400, 
                    "Missing path param. Usage: /delete?path=C:/temp/file.txt");
                return;
            }

            String pathParam = query.substring(query.indexOf("path=") + 5);
            String decodedPath = java.net.URLDecoder.decode(pathParam, StandardCharsets.UTF_8);
            Path path = Paths.get(decodedPath);

            try {
                boolean deleted = Files.deleteIfExists(path);
                if (deleted) {
                    sendResponse(exchange, 200, "File deleted: " + decodedPath);
                } else {
                    sendResponse(exchange, 404, "File not found: " + decodedPath);
                }
            } catch (IOException e) {
                sendResponse(exchange, 500, "Error: " + e.getMessage());
            }
        }
    }
}