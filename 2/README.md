# HTTP Server
HttpServer представляет собой реализацию части протокола HTTP 1.1 с использованием ServerSocketChannel (java.nio).

## Основные возможности
- Поддержка HTTP-методов:
    - GET
    - POST
    - PUT
    - PATCH
    - DELETE
- Обработка различных типов данных:
    - Текст
    - JSON 
    - Файлы
    - Бинарные данные
- Доступ к параметрам запроса (метод, заголовки, путь, тело запроса)
- Гибкая настройка:
    - Выбор хоста и порта
    - Поддержка виртуальных потоков

## Основные компоненты
### HttpServer
Основной класс сервера. Позволяет:
 - Запускать/останавливать сервер
- Добавлять маршруты
- Настраивать параметры работы

```java
// Создание сервера
HttpServer server = new HttpServer(
    "localhost", // хост
    8080,        // порт
    4,           // количество потоков
    false        // использовать виртуальные потоки
);
// Добавление маршрута
server.addRoute("/path", HttpMethod.GET, (req, res) -> {
    // обработка запроса
});
// Запуск сервера
server.start();
```

### HttpRequest

Содержит информацию о входящем запросе:
- Метод (GET, POST и т.д.)
- Путь
- Заголовки
- Тело запроса
- Параметры пути
```java
// Получение параметра пути
String id = request.getPathParam("id");
// Чтение JSON тела
User user = request.getJsonBodyAs(User.class);
// Получение заголовка
String contentType = request.getHeaders().get("Content-Type");
```

### HttpResponse
Позволяет формировать ответ:
- Устанавливать код статуса
- Добавлять заголовки
- Отправлять различные типы данных

```java
// Текстовый ответ
response.setStatusCode(200)
        .setHeader("Content-Type", "text/plain")
        .setBody("Привет!");
// JSON ответ
response.setStatusCode(200)
        .setJsonBody(new Data("OK"));
// Отправка файла
response.setStatusCode(200)
        .setBody(new File("data.pdf"), "application/pdf");
```

## Настройка сервера

При создании сервера можно указать:
- Хост и порт для подключения
- Количество рабочих потоков
- Использовать ли виртуальные потоки 

```java
// Обычный пул из 4 потоков
new HttpServer("localhost", 8080, 4, false);

// Виртуальные потоки (масштабируемость)
new HttpServer("0.0.0.0", 80, 0, true);
```
