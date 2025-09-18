package httpServer;

import ru.spbstu.lab.JsonParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class HttpRequest {
    private HttpMethod method;              // Метод HTTP-запроса (GET, POST и т.д.)
    private String path;                    // Путь запроса (например, "/api/data")
    private String version;                 // Версия протокола HTTP (например, "HTTP/1.1")
    private final Map<String, String> headers = new HashMap<>(); // Заголовки запроса
    private String body;                    // Тело запроса (например, JSON или текст)
    private final Map<String, String> pathParams = new HashMap<>(); // Извлечённые параметры пути


    public static HttpRequest parse(SocketChannel channel) throws IOException {
        HttpRequest request = new HttpRequest();

        InputStream in = Channels.newInputStream(channel);
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));

        // Читаем стартовую строку запроса
        String requestLine = reader.readLine();
        if (requestLine == null || requestLine.isEmpty()) {
            throw new IOException("Empty request");
        }

        String[] parts = requestLine.split(" ");
        if (parts.length < 3) {
            throw new IOException("Invalid request line");
        }

        request.method = HttpMethod.valueOf(parts[0]);
        request.path = parts[1];
        request.version = parts[2];

        // Читаем заголовки
        String line;
        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            int colonIndex = line.indexOf(": ");
            if (colonIndex > 0) {
                String key = line.substring(0, colonIndex);
                String value = line.substring(colonIndex + 2);
                request.headers.put(key, value);
            }
        }

        // Если есть Content-Length — читаем тело
        String contentLengthHeader = request.headers.get("Content-Length");
        if (contentLengthHeader != null) {
            int contentLength = Integer.parseInt(contentLengthHeader);
            char[] bodyChars = new char[contentLength];
            int totalRead = 0;
            while (totalRead < contentLength) {
                int read = reader.read(bodyChars, totalRead, contentLength - totalRead);
                if (read == -1) break;
                totalRead += read;
            }
            request.body = new String(bodyChars, 0, totalRead);
        }

        return request;
    }

    // Извлекает параметры пути на основе заданного шаблона маршрута
    public void extractPathParams(String routePath) {
        // Пример: routePath = "/data/{id}", path = "/data/123"
        String[] routeParts = routePath.split("/");
        String[] pathParts = this.path.split("/");

        for (int i = 0; i < routeParts.length; i++) {
            if (routeParts[i].startsWith("{") && routeParts[i].endsWith("}")) {
                String paramName = routeParts[i].substring(1, routeParts[i].length() - 1);
                if (i < pathParts.length) {
                    pathParams.put(paramName, pathParts[i]);
                }
            }
        }
    }

    // Получить значение параметра пути по имени
    public String getPathParam(String name) {
        return pathParams.get(name);
    }

    public Object getJsonBody() throws JsonParser.jsonException {
        if (body == null || body.isEmpty()) {
            return null;
        }
        return JsonParser.parse(new String(body.getBytes(), StandardCharsets.UTF_8));
    }


    public <T> T getJsonBodyAs(Class<T> clazz) throws JsonParser.jsonException {
        if (body == null || body.isEmpty()) {
            return null;
        }
        return JsonParser.parseToClass(new String(body.getBytes(), StandardCharsets.UTF_8), clazz);
    }

    // Геттеры для доступа к данным запроса
    public HttpMethod getMethod() { return method; }
    public String getPath() { return path; }
    public String getVersion() { return version; }
    public Map<String, String> getHeaders() { return Collections.unmodifiableMap(headers); }
    public String getBody() { return body; }
    public Map<String, String> getPathParams() { return Collections.unmodifiableMap(pathParams); }
}
