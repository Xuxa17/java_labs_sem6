package httpServer;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;

public class Main {
    public static void main(String[] args) {
        try {
            HttpServer server = new HttpServer("localhost", 8082, 1, true);

            server.addRoute("/test/string", HttpMethod.GET, (request, response) -> {
                response.setStatusCode(200)
                        .setHeader("Content-Type", "text/plain")
                        .setBody("This is a plain text response");
            });

            server.addRoute("/test/json", HttpMethod.POST, (request, response) -> {
                try {
                    String jsonData = request.getBody();
                    System.out.println("Received JSON: " + jsonData);

                    response.setStatusCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody("{\"status\":\"success\",\"received\":" + jsonData + "}");
                } catch (Exception e) {
                    response.setStatusCode(500)
                            .setBody("{\"error\":\"Server error\"}");
                }
            });

            server.addRoute("/test/file", HttpMethod.GET, (request, response) -> {
                try {
                    File file = new File("test_file.txt");
                    if (!file.exists()) {
                        // Создаем тестовый файл, если его нет
                        Files.write(file.toPath(), "This is test file content".getBytes());
                    }

                    response.setStatusCode(200)
                            .setBody(file, "text/plain");
                } catch (IOException e) {
                    response.setStatusCode(500)
                            .setBody("File error: " + e.getMessage());
                }
            });

            server.addRoute("/test/binary", HttpMethod.POST, (request, response) -> {
                try {
                    byte[] binaryData = request.getBody().getBytes(StandardCharsets.ISO_8859_1);
                    System.out.println("Received binary data length: " + binaryData.length);

                    // Отправляем обратно в Base64 для проверки
                    String base64Response = Base64.getEncoder().encodeToString(binaryData);
                    response.setStatusCode(200)
                            .setHeader("Content-Type", "text/plain")
                            .setBody("Received binary data (Base64): " + base64Response);
                } catch (Exception e) {
                    response.setStatusCode(500)
                            .setBody("Binary data error: " + e.getMessage());
                }
            });

            server.start();
            System.out.println("Server started on http://localhost:8082");
            System.out.println("Test endpoints:");
            System.out.println("GET  http://localhost:8082/test/string  - Test string handling");
            System.out.println("GET  http://localhost:8082/test/file    - Test file handling");

        } catch (IOException e) {
            System.err.println("Failed to start server:");
            e.printStackTrace();
        }
    }
}
