import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

import ru.spbstu.lab.JsonParser;
import httpServer.*;

public class JsonProcessor {
    private static final ObjectMapper jacksonMapper = new ObjectMapper();
    private static boolean useJackson = true;
    private static final Path filePath = Paths.get("data.json");

    public static void setUseJackson(boolean useJackson) {
        JsonProcessor.useJackson = useJackson;
    }

    public static Map<String, Object> parseJson(String json) throws IOException {
        if (useJackson) {
            return jacksonParse(json);
        } else {
            return myParse(json);
        }
    }

    private static Map<String, Object> myParse(String json) throws IOException {
        try {
            Object parsed = JsonParser.parse(json);
            if (parsed instanceof Map) {
                return (Map<String, Object>) parsed;
            }
            throw new IOException("Expected JSON object but got: " + parsed.getClass());
        } catch (JsonParser.jsonException e) {
            throw new IOException("Failed to parse JSON with custom parser: " + e.getMessage(), e);
        }
    }

    private static Map<String, Object> jacksonParse(String json) throws IOException {
        try {
            return jacksonMapper.readValue(json, Map.class);
        } catch (JsonProcessingException e) {
            throw new IOException("Failed to parse JSON with Jackson: " + e.getMessage(), e);
        }
    }

    public static String toJson(Object data) throws IOException {
        if (useJackson) {
            return jacksonMapper.writeValueAsString(data);
        } else {
            try {
                return JsonParser.toJson(data);
            } catch (JsonParser.jsonException e) {
                throw new IOException("Failed to serialize with custom parser: " + e.getMessage(), e);
            }
        }
    }

    public static void configureServer(HttpServer server, boolean useVirtualThreads, boolean useJacksonParser) {
        JsonProcessor.setUseJackson(useJacksonParser);
        server.addRoute("/req1", HttpMethod.POST, (request, response) -> {
            try {
                Map<String, Object> data = parseJson(request.getBody());
                String jsonData = toJson(data);
                Files.write(filePath, jsonData.getBytes());

                String fileContent = new String(Files.readAllBytes(filePath));
                Map<String, Object> storedData = parseJson(fileContent);

                response.setStatusCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(toJson(Map.of("status", "success", "data", storedData)));
            } catch (Exception e) {
                response.setStatusCode(500)
                        .setBody("Error: " + e.getMessage());
            }
        });

        // Request 2: Perform calculations
        server.addRoute("/req2", HttpMethod.POST, (request, response) -> {
            try {
                // Parse JSON from request
                Map<String, Object> data = parseJson(request.getBody());

                // Perform calculations
                Map<String, Object> result = performCalculations(data);

                response.setStatusCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(toJson(result));
            } catch (Exception e) {
                response.setStatusCode(500)
                        .setBody("Error: " + e.getMessage());
            }
        });



    }

    private static Map<String, Object> performCalculations(Map<String, Object> data) {
        int numbersCount = 0;
        double numbersSum = 0.0;
        int stringsCount = 0;
        StringBuilder concatenatedStrings = new StringBuilder();

        for (Map.Entry<String, Object> entry : data.entrySet()) {
            Object value = entry.getValue();

            if (value instanceof Number) {
                numbersCount++;
                numbersSum += ((Number) value).doubleValue();
            } else if (value instanceof String) {
                stringsCount++;
                concatenatedStrings.append(value);
            } else if (value instanceof Collection) {
                for (Object item : (Collection<?>) value) {
                    if (item instanceof Number) {
                        numbersCount++;
                        numbersSum += ((Number) item).doubleValue();
                    } else if (item instanceof String) {
                        stringsCount++;
                        concatenatedStrings.append(item);
                    }
                }
            }
        }

        return Map.of(
                "numbersCount", numbersCount,
                "numbersSum", numbersSum,
                "stringsCount", stringsCount,
                "concatenatedStrings", concatenatedStrings.toString()
        );
    }
}