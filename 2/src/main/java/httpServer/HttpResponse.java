package httpServer;
import ru.spbstu.lab.JsonParser;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

public class HttpResponse {
    // Код статуса по умолчанию — 200 OK
    private int statusCode = 200;
    private String statusMessage = "OK";

    // Хранилище заголовков ответа
    private final Map<String, String> headers = new HashMap<>();

    // Тело ответа в виде байтов
    private byte[] body;

    // Тело ответа в виде файла
    private File fileBody;

    // Устанавливает код и сообщение статуса, возвращает текущий объект для цепочки вызовов
    public HttpResponse setStatusCode(int code) {
        this.statusCode = code;
        this.statusMessage = getStatusMessage(code);
        return this;
    }

    // Устанавливает заголовок и его значение
    public HttpResponse setHeader(String name, String value) {
        headers.put(name, value);
        return this;
    }

    // Устанавливает тело ответа в виде строки (текст/HTML/JSON и т.д.)
    public void setBody(String body) {
        this.body = body.getBytes(StandardCharsets.UTF_8);
        headers.put("Content-Length", String.valueOf(this.body.length));
    }

    // Устанавливает тело ответа в формате JSON, используя статический JsonParser
    public HttpResponse setJsonBody(Object data) throws JsonParser.jsonException {
        String json = JsonParser.toJson(data); // Используем статический метод
        this.body = json.getBytes(StandardCharsets.UTF_8);
        headers.put("Content-Type", "application/json");
        headers.put("Content-Length", String.valueOf(this.body.length));
        return this;
    }

    // Устанавливает тело ответа как массив байтов
    public void setBody(byte[] body) {
        this.body = body;
        headers.put("Content-Length", String.valueOf(body.length));
    }

    // Устанавливает тело ответа как файл и указывает тип содержимого
    public void setBody(File file, String contentType) throws IOException {
        this.fileBody = file;
        headers.put("Content-Type", contentType);
        headers.put("Content-Length", String.valueOf(file.length()));
    }


    public void write(SocketChannel channel) throws IOException {
        // Формируем строку статуса и заголовки
        StringBuilder response = new StringBuilder();
        response.append("HTTP/1.1 ")
                .append(statusCode)
                .append(" ")
                .append(statusMessage)
                .append("\r\n");

        // Добавляем заголовок для закрытия соединения
        headers.put("Connection", "close");

        // Добавляем все заголовки в ответ
        headers.forEach((name, value) ->
                response.append(name).append(": ").append(value).append("\r\n"));

        response.append("\r\n"); // Завершаем заголовки пустой строкой

        // Отправляем заголовки клиенту
        ByteBuffer headerBuffer = ByteBuffer.wrap(
                response.toString().getBytes(StandardCharsets.UTF_8));
        channel.write(headerBuffer);

        // Отправляем тело ответа, если оно есть
        if (fileBody != null) {
            // Читаем содержимое файла и отправляем
            byte[] fileContent = Files.readAllBytes(fileBody.toPath());
            ByteBuffer fileBuffer = ByteBuffer.wrap(fileContent);
            channel.write(fileBuffer);
        } else if (body != null) {
            // Отправляем тело в виде байтов
            ByteBuffer bodyBuffer = ByteBuffer.wrap(body);
            channel.write(bodyBuffer);
        }
    }


    // Возвращает стандартное сообщение по коду статуса
    private String getStatusMessage(int code) {
        switch (code) {
            case 200: return "OK";
            case 201: return "Created";
            case 400: return "Bad Request";
            case 404: return "Not Found";
            case 500: return "Internal Server Error";
            default: return "Unknown";
        }
    }
}
