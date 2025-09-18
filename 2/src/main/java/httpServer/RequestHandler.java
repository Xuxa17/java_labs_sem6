package httpServer;

import ru.spbstu.lab.JsonParser;

@FunctionalInterface
public interface RequestHandler {
    void handle(HttpRequest request, HttpResponse response) throws JsonParser.jsonException;
}
