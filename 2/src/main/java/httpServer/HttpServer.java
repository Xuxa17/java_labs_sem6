package httpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.Map;
import java.util.concurrent.*;
import java.util.regex.Pattern;

public class HttpServer {
    private final String host;       // Хост для привязки сервера
    private final int port;         // Порт для привязки сервера
    private final int threadCount;  // Количество потоков в пуле (0 для виртуальных потоков)
    private final boolean isVirtual; // Использовать ли виртуальные потоки
    private ServerSocketChannel serverChannel; // канал сервера
    private ExecutorService executor;         // Пул потоков для обработки запросов
    private final ConcurrentHashMap<String, ConcurrentHashMap<HttpMethod, RequestHandler>> routes = new ConcurrentHashMap<>(); // Маршруты
    private volatile boolean running = false; // Флаг работы сервера

    public HttpServer(String host, int port, int threadCount, boolean isVirtual) {
        this.host = host;
        this.port = port;
        this.threadCount = threadCount;
        this.isVirtual = isVirtual;
    }

    public synchronized void start() throws IOException {
        if (running) return; // Если сервер уже работает, ничего не делаем

        // Настройка серверного канала
        serverChannel = ServerSocketChannel.open();
        serverChannel.bind(new InetSocketAddress(host, port));
        serverChannel.configureBlocking(true); // Явно устанавливаем блокирующий режим

        // Создаем пул потоков в зависимости от конфигурации
        if (isVirtual) {
            executor = Executors.newFixedThreadPool(
                    threadCount > 0 ? threadCount : Runtime.getRuntime().availableProcessors(),
                    Thread.ofVirtual().factory()
            );
        } else {
            executor = Executors.newFixedThreadPool(
                    threadCount > 0 ? threadCount : Runtime.getRuntime().availableProcessors()
            );
        }

        running = true;
        // Запускаем поток-акцептор с именем "HttpServer-Acceptor"
        Thread acceptThread = new Thread(this::acceptLoop, "HttpServer-Acceptor");
        acceptThread.start();
    }


    private void acceptLoop() {
        try {
            while (running) {
                // Принимаем новое соединение
                SocketChannel clientChannel = serverChannel.accept();
                // Передаем обработку соединения в пул потоков
                executor.submit(() -> handleConnection(clientChannel));
            }
        } catch (IOException e) {
            if (running) { // Игнорируем ошибку, если сервер остановлен
                e.printStackTrace();
            }
        }
    }

    public void stop() throws IOException {
        running = false; // Устанавливаем флаг остановки

        if (serverChannel != null) {
            serverChannel.close(); // Закрываем серверный канал
        }
        if (executor != null) {
            executor.shutdownNow(); // Останавливаем пул потоков
        }
    }

    public void addRoute(String path, HttpMethod method, RequestHandler handler) {
        String normalizedPath = normalizePath(path);

        ConcurrentHashMap<HttpMethod, RequestHandler> methods = routes.get(normalizedPath);
        if (methods != null && methods.containsKey(method)) {
            throw new IllegalStateException("Route " + normalizedPath + " with method " + method + " already exists");
        }

        routes.computeIfAbsent(normalizedPath, k -> new ConcurrentHashMap<>())
                .put(method, handler);
    }


    private void handleConnection(SocketChannel clientChannel) {
        try {
            HttpRequest request = HttpRequest.parse(clientChannel);
            HttpResponse response = new HttpResponse();

            String path = normalizePath(request.getPath());
            RequestHandler handler = null;
            String matchedRoute = null;

            // Ищем подходящий маршрут с учетом параметров
            for (Map.Entry<String, ConcurrentHashMap<HttpMethod, RequestHandler>> entry : routes.entrySet()) {
                String routePath = entry.getKey();
                if (matchesRoute(path, routePath)) {
                    request.extractPathParams(routePath);
                    handler = entry.getValue().get(request.getMethod());
                    matchedRoute = routePath;
                    break;
                }
            }

            if (handler != null) {
                handler.handle(request, response);
            } else {
                response.setStatusCode(404)
                        .setBody("Not Found");
            }

            response.write(clientChannel);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                clientChannel.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private boolean matchesRoute(String requestPath, String routePath) {
        // Простая проверка для маршрутов с параметрами
        String regex = routePath.replaceAll("\\{[^/]+\\}", "[^/]+");
        return Pattern.matches(regex, requestPath);
    }

    private String normalizePath(String path) {
        return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }
}
