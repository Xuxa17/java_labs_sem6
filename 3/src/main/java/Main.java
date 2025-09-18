import com.fasterxml.jackson.databind.ObjectMapper;
import ru.spbstu.lab.JsonParser;
import httpServer.*;

import java.io.IOException;
import java.util.Map;


public class Main {
    public static void main(String[] args) throws IOException {
        // Парсим аргументы командной строки
        boolean useVirtualThreads = false;
        boolean useJackson = true;

        // Создаем сервер
        HttpServer server = new HttpServer("localhost", 8082, 100, useVirtualThreads);

        // Настраиваем обработчики запросов
        JsonProcessor.configureServer(server, useVirtualThreads, useJackson);

        // Запускаем сервер
        server.start();
        System.out.println("Server started with:");
        System.out.println("Threads: " + (useVirtualThreads ? "VIRTUAL" : "CLASSIC"));
        System.out.println("Parser: " + (useJackson ? "JACKSON" : "OWN"));

        // Добавляем ожидание завершения работы сервера
        try {
            System.out.println("Press Enter to stop the server...");
            System.in.read();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            server.stop();
            System.out.println("Server stopped");
        }
    }
}