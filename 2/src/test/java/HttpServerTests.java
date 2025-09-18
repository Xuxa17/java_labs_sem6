import httpServer.*;
import org.junit.jupiter.api.*;
import ru.spbstu.lab.JsonParser;

import java.io.*;
import java.lang.reflect.Field;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

public class HttpServerTests {
    private static final int TEST_PORT = 8081;
    private static final String TEST_HOST = "localhost";
    private HttpServer server;
    private Thread serverThread;
    private final ConcurrentHashMap<String, Map<String, Object>> dataStore = new ConcurrentHashMap<>();

    @BeforeEach
    public void setUpServer() throws IOException, InterruptedException {
        server = new HttpServer(TEST_HOST, TEST_PORT, 4, false);

        // Basic routes
        server.addRoute("/greet", HttpMethod.GET, (request, response) -> {
            response.setStatusCode(200)
                    .setHeader("Content-Type", "text/plain")
                    .setBody("Welcome to our server");
        });

        server.addRoute("/send-data", HttpMethod.POST, (request, response) -> {
            String body = request.getBody() != null ? request.getBody() : "";
            response.setStatusCode(200)
                    .setHeader("Content-Type", "text/plain")
                    .setBody("Received data: " + body);
        });

        server.addRoute("/update-item", HttpMethod.PUT, (request, response) -> {
            String body = request.getBody() != null ? request.getBody() : "";
            response.setStatusCode(200)
                    .setHeader("Content-Type", "text/plain")
                    .setBody("Updated with: " + body);
        });

        server.addRoute("/remove-item", HttpMethod.DELETE, (request, response) -> {
            response.setStatusCode(200)
                    .setHeader("Content-Type", "text/plain")
                    .setBody("Item removed successfully");
        });

        server.addRoute("/modify-user", HttpMethod.PATCH, (request, response) -> {
            String body = request.getBody() != null ? request.getBody() : "";
            response.setStatusCode(200)
                    .setHeader("Content-Type", "text/plain")
                    .setBody("User modified: " + body);
        });

        server.addRoute("/check-headers", HttpMethod.GET, (request, response) -> {
            String client = request.getHeaders().getOrDefault("Client-Name", "Unknown-Client");
            response.setStatusCode(200)
                    .setHeader("X-Server-Response", "HelloClient")
                    .setBody("Client identification: " + client);
        });

        // Additional routes for extended testing
        server.addRoute("/plain-text", HttpMethod.GET, (request, response) -> {
            response.setStatusCode(200)
                    .setHeader("Content-Type", "text/plain")
                    .setBody("This is plain text content");
        });

        server.addRoute("/process-json", HttpMethod.POST, (request, response) -> {
            try {
                Object jsonData = request.getJsonBody();
                response.setStatusCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("{\"result\":\"processed\",\"dataSize\":" + jsonData.toString().length() + "}");
            } catch (Exception e) {
                response.setStatusCode(400)
                        .setBody("{\"error\":\"Bad JSON format\"}");
            }
        });

        server.addRoute("/test-json-parsing", HttpMethod.POST, (request, response) -> {
            try {
                // Используем рефлексию для доступа к приватному полю body
                Field bodyField = HttpRequest.class.getDeclaredField("body");
                bodyField.setAccessible(true);
                String body = (String) bodyField.get(request);

                TestData data = JsonParser.parseToClass(body, TestData.class);
                response.setStatusCode(200)
                        .setJsonBody(Map.of(
                                "receivedName", data.getName(),
                                "receivedValue", data.getValue()
                        ));
            } catch (Exception e) {
                response.setStatusCode(400)
                        .setBody("Error: " + e.getMessage());
            }
        });

        startServer();
    }

    private void startServer() {
        serverThread = new Thread(() -> {
            try {
                server.start();
            } catch (IOException e) {
                fail("Server failed to start: " + e.getMessage());
            }
        });
        serverThread.start();
        try {
            Thread.sleep(200); // Give server time to start
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @AfterEach
    public void stopServer() {
        if (server != null) {
            try {
                server.stop();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (serverThread != null) {
            try {
                serverThread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        dataStore.clear();
    }



    // HTTP method tests
    @Test
    public void testSimpleGetRequest() throws Exception {
        String response = sendHttpRequest("GET /greet HTTP/1.1\r\nHost: " + TEST_HOST + "\r\n\r\n");
        assertResponseContains(response, "HTTP/1.1 200 OK", "testSimpleGetRequest status");
        assertResponseContains(response, "Welcome to our server", "testSimpleGetRequest body");
    }

    @Test
    public void testPostDataHandling() throws Exception {
        String body = "Sample post content";
        String request = "POST /send-data HTTP/1.1\r\n" +
                "Host: " + TEST_HOST + "\r\n" +
                "Content-Length: " + body.length() + "\r\n" +
                "\r\n" +
                body;

        String response = sendHttpRequest(request);
        assertResponseContains(response, "HTTP/1.1 200 OK", "testPostDataHandling status");
        assertResponseContains(response, "Received data: " + body, "testPostDataHandling body");
    }

    @Test
    public void testPutDataUpdate() throws Exception {
        String body = "New item details";
        String request = "PUT /update-item HTTP/1.1\r\n" +
                "Host: " + TEST_HOST + "\r\n" +
                "Content-Length: " + body.length() + "\r\n" +
                "\r\n" +
                body;

        String response = sendHttpRequest(request);
        assertResponseContains(response, "HTTP/1.1 200 OK", "testPutDataUpdate status");
        assertResponseContains(response, "Updated with: " + body, "testPutDataUpdate body");
    }

    @Test
    public void testPatchUserModification() throws Exception {
        String body = "Updated user profile";
        String request = "PATCH /modify-user HTTP/1.1\r\n" +
                "Host: " + TEST_HOST + "\r\n" +
                "Content-Length: " + body.length() + "\r\n" +
                "\r\n" +
                body;

        String response = sendHttpRequest(request);
        assertResponseContains(response, "HTTP/1.1 200 OK", "testPatchUserModification status");
        assertResponseContains(response, "User modified: " + body, "testPatchUserModification body");
    }

    @Test
    public void testDeleteItemRemoval() throws Exception {
        String response = sendHttpRequest("DELETE /remove-item HTTP/1.1\r\nHost: " + TEST_HOST + "\r\n\r\n");
        assertResponseContains(response, "HTTP/1.1 200 OK", "testDeleteItemRemoval status");
        assertResponseContains(response, "Item removed successfully", "testDeleteItemRemoval body");
    }

    // Error handling tests
    @Test
    public void testInvalidEndpoint() throws Exception {
        String response = sendHttpRequest("GET /non-existent-route HTTP/1.1\r\nHost: " + TEST_HOST + "\r\n\r\n");
        assertResponseContains(response, "HTTP/1.1 404 Not Found", "testInvalidEndpoint status");
    }

    @Test
    public void testUnsupportedMethod() throws Exception {
        String response = sendHttpRequest("POST /greet HTTP/1.1\r\nHost: " + TEST_HOST + "\r\n\r\n");
        assertResponseContains(response, "HTTP/1.1 404 Not Found", "testUnsupportedMethod status");
    }

    // Header tests
    @Test
    public void testCustomHeaders() throws Exception {
        String request = "GET /check-headers HTTP/1.1\r\n" +
                "Host: " + TEST_HOST + "\r\n" +
                "Client-Name: TestApplication\r\n" +
                "\r\n";

        String response = sendHttpRequest(request);
        assertResponseContains(response, "HTTP/1.1 200 OK", "testCustomHeaders status");
        assertResponseContains(response, "Client identification: TestApplication", "testCustomHeaders body");
        assertResponseContains(response, "X-Server-Response: HelloClient", "testCustomHeaders header");
    }

    // Content handling tests
    @Test
    public void testPlainTextResponse() throws Exception {
        URL url = new URL("http://" + TEST_HOST + ":" + TEST_PORT + "/plain-text");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        assertEquals(200, conn.getResponseCode());
        assertEquals("text/plain", conn.getContentType());

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            assertEquals("This is plain text content", reader.readLine());
        }
    }

    @Test
    public void testJsonProcessing() throws Exception {
        URL url = new URL("http://" + TEST_HOST + ":" + TEST_PORT + "/process-json");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);

        String jsonInput = "{\"product\":\"Laptop\", \"price\":999.99}";
        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonInput.getBytes(StandardCharsets.UTF_8));
        }

        assertEquals(200, conn.getResponseCode());
        assertEquals("application/json", conn.getContentType());

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            assertTrue(reader.readLine().contains("\"result\":\"processed\""));
        }
    }

    // File operations tests
    @Test
    public void testFileContentDelivery() throws Exception {
        File tempFile = File.createTempFile("temp-content", ".txt");
        Files.write(tempFile.toPath(), "Sample file content".getBytes());

        server.addRoute("/get-file", HttpMethod.GET, (request, response) -> {
            try {
                response.setStatusCode(200)
                        .setBody(tempFile, "text/plain");
            } catch (IOException e) {
                response.setStatusCode(500)
                        .setBody("File processing error");
            }
        });

        try {
            URL url = new URL("http://" + TEST_HOST + ":" + TEST_PORT + "/get-file");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();

            assertEquals(200, conn.getResponseCode());
            assertEquals("text/plain", conn.getContentType());

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                assertEquals("Sample file content", reader.readLine());
            }
        } finally {
            tempFile.delete();
        }
    }

    // Additional tests
    @Test
    public void testDuplicateRouteDetection() throws Exception {
        server.addRoute("/unique-route", HttpMethod.GET, (request, response) -> {
            response.setStatusCode(200)
                    .setBody("Original handler");
        });

        // Attempt to add duplicate route
        assertThrows(IllegalStateException.class, () -> {
            server.addRoute("/unique-route", HttpMethod.GET, (request, response) -> {
                response.setStatusCode(200)
                        .setBody("Duplicate handler");
            });
        });

        startServer();

        // Verify original handler works
        URL url = new URL("http://" + TEST_HOST + ":" + TEST_PORT + "/unique-route");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            assertEquals("Original handler", reader.readLine());
        }
    }

    @Test
    public void testRequestHeaderProcessing() throws Exception {
        server.addRoute("/header-check", HttpMethod.GET, (request, response) -> {
            String clientType = request.getHeaders().get("Client-Type");
            response.setStatusCode(200)
                    .setHeader("Content-Type", "text/plain")
                    .setBody("Client type: " + clientType);
        });
        startServer();

        URL url = new URL("http://" + TEST_HOST + ":" + TEST_PORT + "/header-check");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestProperty("Client-Type", "Mobile");

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            assertEquals("Client type: Mobile", reader.readLine());
        }
    }

    // Helper methods
    private String sendHttpRequest(String request) throws IOException {
        try (Socket socket = new Socket(TEST_HOST, TEST_PORT);
             OutputStream out = socket.getOutputStream();
             InputStream in = socket.getInputStream()) {

            out.write(request.getBytes(StandardCharsets.UTF_8));
            out.flush();

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] data = new byte[1024];
            int bytesRead;
            while ((bytesRead = in.read(data)) != -1) {
                buffer.write(data, 0, bytesRead);
            }
            return buffer.toString(StandardCharsets.UTF_8);
        }
    }

    private void assertResponseContains(String response, String expected, String testName) {
        if (!response.contains(expected)) {
            fail(testName + " failed. Expected '" + expected + "' in response:\n" + response);
        }
    }

    public static class TestData {
        private String name;
        private int value;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getValue() {
            return value;
        }

        public void setValue(int value) {
            this.value = value;
        }
    }



    @Test
    public void testJsonParsing() throws Exception {
        String json = "{\"product\":\"Laptop\",\"price\":999.99}";
        String request = "POST /process-json HTTP/1.1\r\n" +
                "Host: " + TEST_HOST + "\r\n" +
                "Content-Type: application/json\r\n" +
                "Content-Length: " + json.length() + "\r\n" +
                "\r\n" +
                json;

        String response = sendHttpRequest(request);
        assertResponseContains(response, "HTTP/1.1 200 OK", "testJsonParsing status");
        assertResponseContains(response, "\"result\":\"processed\"", "testJsonParsing result");
        assertResponseContains(response, "\"dataSize\":", "testJsonParsing data size");
    }

    @Test
    public void testGetJsonBodyAs() throws Exception {
        // Подготавливаем тестовые данные
        TestData testData = new TestData();
        testData.setName("TestUser");
        testData.setValue(42);

        String json = JsonParser.toJson(testData);
        String request = "POST /test-json-parsing HTTP/1.1\r\n" +
                "Host: " + TEST_HOST + "\r\n" +
                "Content-Type: application/json\r\n" +
                "Content-Length: " + json.length() + "\r\n" +
                "\r\n" +
                json;

        String response = sendHttpRequest(request);

        // Проверяем результаты
        assertResponseContains(response, "HTTP/1.1 200 OK", "testGetJsonBodyAs status");
        assertResponseContains(response, "\"receivedName\":\"TestUser\"", "testGetJsonBodyAs name");
        assertResponseContains(response, "\"receivedValue\":42", "testGetJsonBodyAs value");
    }

    @Test
    public void testGetJsonBodyAsWithInvalidData() throws Exception {
        String invalidJson = "{invalid json}";
        String request = "POST /test-json-parsing HTTP/1.1\r\n" +
                "Host: " + TEST_HOST + "\r\n" +
                "Content-Type: application/json\r\n" +
                "Content-Length: " + invalidJson.length() + "\r\n" +
                "\r\n" +
                invalidJson;

        String response = sendHttpRequest(request);
        // Проверка статуса
        assertResponseContains(response, "HTTP/1.1 400 Bad Request", "testGetJsonBodyAsWithInvalidData status");

        // Проверка, что в ответе есть текст ошибки
        assertTrue(response.contains("Error:"), "testGetJsonBodyAsWithInvalidData error must contain error message");

    }

}

