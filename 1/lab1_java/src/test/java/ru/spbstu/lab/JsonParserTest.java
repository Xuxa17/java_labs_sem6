package ru.spbstu.lab;

import org.junit.jupiter.api.*;
import ru.spbstu.lab.animal.*;

import java.lang.reflect.Field;
import java.util.*;

import static org.junit.Assert.*;

public class JsonParserTest {
    //проверка на парсинг простого json-объекта в map
    @Test
    public void testParseSimpleObjectWithMixedTypes() throws JsonParser.jsonException {
        String json = "{\"username\":\"john_doe\",\"score\":95.5,\"isActive\":true,\"tags\":[\"user\",\"premium\"]}";
        Object result = JsonParser.parse(json);

        assertTrue(result instanceof Map);
        Map<?, ?> map = (Map<?, ?>) result;
        assertEquals("john_doe", map.get("username"));
        assertEquals(95.5, map.get("score"));
        assertEquals(true, map.get("isActive"));
        assertTrue(map.get("tags") instanceof List);
        List<?> tags = (List<?>) map.get("tags");
        assertEquals("premium", tags.get(1));
    }

    //проверка на парсинг json-объекта с вложенным json-объектом в map
    @Test
    public void testParseDeeplyNestedObject() throws JsonParser.jsonException {
        String json = "{\"company\":{\"name\":\"TechCorp\",\"address\":{\"city\":\"New York\",\"zip\":10001}}}";
        Object result = JsonParser.parse(json);

        assertTrue(result instanceof Map);
        Map<?, ?> company = (Map<?, ?>) ((Map<?, ?>) result).get("company");
        assertEquals("TechCorp", company.get("name"));

        Map<?, ?> address = (Map<?, ?>) company.get("address");
        assertEquals("New York", address.get("city"));
        assertEquals(10001, address.get("zip"));
    }

    //проверка на парсинг json-массива в List<Object>
    @Test
    public void testParseMixedTypeArray() throws JsonParser.jsonException {
        String json = "[null, 42, \"text\", false, [1, 2], {\"a\":1}]";
        Object result = JsonParser.parse(json);

        assertTrue(result instanceof List);
        List<?> list = (List<?>) result;
        assertNull(list.get(0));
        assertEquals(42, list.get(1));
        assertEquals("text", list.get(2));
        assertEquals(false, list.get(3));
        assertTrue(list.get(4) instanceof List);
        assertTrue(list.get(5) instanceof Map);
    }

    //проверка на парсинг json-объекта с вложенным json-объектом и массивом в качестве ключа в map
    @Test
    public void testParseComplexStructure() throws JsonParser.jsonException {
        String json = "{\"users\":[{\"id\":1,\"roles\":[\"admin\"]},{\"id\":2}],\"meta\":{\"count\":2}}";
        Object result = JsonParser.parse(json);

        assertTrue(result instanceof Map);
        Map<?, ?> root = (Map<?, ?>) result;

        List<?> users = (List<?>) root.get("users");
        assertEquals(2, users.size());

        Map<?, ?> firstUser = (Map<?, ?>) users.get(0);
        assertEquals(1, firstUser.get("id"));
        assertTrue(firstUser.get("roles") instanceof List);

        Map<?, ?> meta = (Map<?, ?>) root.get("meta");
        assertEquals(2, meta.get("count"));
    }

    // Проверка парсинга JSON в класс Book
    @Test
    public void testParseBookToClass() throws JsonParser.jsonException {
        String json = "{"
                + "\"title\": \"The Lord of the Rings\","
                + "\"author\": \"J.R.R. Tolkien\","
                + "\"year\": 1954,"
                + "\"isBestseller\": true,"
                + "\"genres\": [\"Fantasy\", \"Adventure\"],"
                + "\"rating\": {\"averageRating\": 4.5, \"reviewCount\": 1000}"
                + "}";

        Book book = JsonParser.parseToClass(json, Book.class);

        assertEquals("The Lord of the Rings", book.getTitle());
        assertEquals("J.R.R. Tolkien", book.getAuthor());
        assertEquals(1954, book.getYear());
        assertTrue(book.isBestseller());
        assertTrue(book.getGenres().contains("Fantasy"));
        double res1 = book.getRating().getAverageRating();
        assertEquals(4.5, res1, 0.001);//добавляем дельту для более точного сравнения
        assertEquals(1000, book.getRating().getReviewCount());
    }

    // Проверка парсинга с наследованием
    @Test
    public void testParseEbookToClass() throws JsonParser.jsonException {
        String json = "{"
                + "\"title\": \"Clean Code\","
                + "\"author\": \"Robert Martin\","
                + "\"year\": 2008,"
                + "\"format\": \"EPUB\","
                + "\"drmProtected\": false"
                + "}";

        Book.Ebook ebook = JsonParser.parseToClass(json, Book.Ebook.class);

        assertEquals("Clean Code", ebook.getTitle());
        assertEquals("Robert Martin", ebook.getAuthor());
        assertEquals(2008, ebook.getYear());
        assertEquals("EPUB", ebook.getFormat());
        assertFalse(ebook.isDrmProtected());
    }

    // Проверка сериализации Book в JSON
    @Test
    public void testSerializeBook() throws  JsonParser.jsonException {
        Book book = new Book();
        book.setTitle("Dune");
        book.setAuthor("Frank Herbert");
        book.setYear(1965);
        book.setBestseller(true);
        book.setGenres(List.of("Sci-Fi", "Adventure"));

        Book.Rating rating = new Book.Rating();
        rating.setAverageRating(4.25);
        rating.setReviewCount(500);
        book.setRating(rating);

        String result = JsonParser.toJson(book);

        assertTrue(result.contains("\"title\":\"Dune\""));
        assertTrue(result.contains("\"author\":\"Frank Herbert\""));
        assertTrue(result.contains("\"year\":1965"));
        assertTrue(result.contains("\"isBestseller\":true"));
        assertTrue(result.contains("\"genres\":[\"Sci-Fi\",\"Adventure\"]"));
        assertTrue(result.contains("\"averageRating\":4.25"));
        assertTrue(result.contains("\"reviewCount\":500"));
    }

    // Проверка сериализации с наследованием
    @Test
    public void testSerializeEbook() throws JsonParser.jsonException {
        Book.Ebook ebook = new Book.Ebook();
        ebook.setTitle("Effective Java");
        ebook.setAuthor("Joshua Bloch");
        ebook.setYear(2017);
        ebook.setFormat("PDF");
        ebook.setDrmProtected(true);

        String result = JsonParser.toJson(ebook);

        assertTrue(result.contains("\"title\":\"Effective Java\""));
        assertTrue(result.contains("\"author\":\"Joshua Bloch\""));
        assertTrue(result.contains("\"year\":2017"));
        assertTrue(result.contains("\"format\":\"PDF\""));
        assertTrue(result.contains("\"drmProtected\":true"));
    }


    @Test
    public void testParseCustomCatClass() throws Exception {
        Cat originalCat = new Cat(new Tail(),
                new Paw(true, new Claw(), new Claw(), new Claw(), new Claw()),
                new Paw(true, new Claw(), new Claw(), new Claw(), new Claw()),
                new Paw(false, new Claw(), new Claw(), new Claw(), new Claw()),
                new Paw(false, new Claw(), new Claw(), new Claw(), new Claw())
        );

        String json1 = JsonParser.toJson(originalCat);


        JsonParser.registerCustomDeserializer(Paw.class, new PawDeserializer());
        JsonParser.registerCustomDeserializer(Cat.class, new CatDeserializer());

        Cat parsedCat = JsonParser.parseToClass(json1, Cat.class);
        String json2 = JsonParser.toJson(parsedCat);

        assertEquals(json1,json2);

        Field partsField = Cat.class.getDeclaredField("parts");
        partsField.setAccessible(true);
        List<AnimalPart> parts = (List<AnimalPart>) partsField.get(parsedCat);

        assertTrue(parts.get(0) instanceof Tail);
        assertTrue(parts.get(1) instanceof Paw);
        assertTrue(parts.get(2) instanceof Paw);
        assertTrue(parts.get(3) instanceof Paw);
        assertTrue(parts.get(4) instanceof Paw);
    }

    //проверка на преобразование null
    @Test
    public void testSerializeNull() throws JsonParser.jsonException {
        String result = JsonParser.toJson(null);
        assertEquals("null", result);
    }


    @Test
    public void testSerializeStringWithEscapes() throws JsonParser.jsonException {
        String result = JsonParser.toJson("Line1\nLine2\tTab\"Quote");
        assertEquals("\"Line1\\nLine2\\tTab\\\"Quote\"", result);
    }
    //проверка на преобразование числа
    @Test
    public void testSerializeLongNumber() throws  JsonParser.jsonException {
        String result = JsonParser.toJson(9876543210L);
        assertEquals("9876543210", result);
    }

    //проверка на преобразование boolean
    @Test
    public void testSerializeBoolean() throws JsonParser.jsonException {
        String result = JsonParser.toJson(true);
        assertEquals("true", result);
    }

    //проверка на преобразование Map
    @Test
    public void testMapSerialization() throws JsonParser.jsonException {
        Map<String, Object> testMap = new HashMap<>();
        testMap.put("name", "John");
        testMap.put("age", 30);

        String jsonResult = JsonParser.toJson(testMap);
        assertEquals("{\"name\":\"John\",\"age\":30}", jsonResult);
    }

    //проверка на преобразование List
    @Test
    public void testListSerialization() throws JsonParser.jsonException {
        List<Object> testList = new ArrayList<>();
        testList.add("hello");
        testList.add(42);
        testList.add(true);
        testList.add(null);

        String jsonResult = JsonParser.toJson(testList);
        assertEquals("[\"hello\",42,true,null]", jsonResult);
    }



    @Test
    public void testMixedTypeArrayParsing() throws JsonParser.jsonException {
        // Подготовка
        String json = "[42, \"тест\", false, null, 1.618]";

        // Выполнение
        List<Object> result = (List<Object>) JsonParser.parse(json);

        // Проверки
        assertEquals(5, result.size());

        assertEquals(42, result.get(0));
        assertEquals("тест", result.get(1));
        assertEquals(false, result.get(2));
        assertNull(result.get(3));
        assertEquals(1.618, result.get(4));

        // Проверка типов
        assertTrue(result.get(0) instanceof Integer);
        assertTrue(result.get(1) instanceof String);
        assertTrue(result.get(2) instanceof Boolean);
        assertNull(result.get(3));
        assertTrue(result.get(4) instanceof Double);
    }

    @Test
    public void testEmptyArray() throws JsonParser.jsonException {
        List<Object> result = (List<Object>) JsonParser.parse("[]");
        assertTrue(result.isEmpty());
    }


    @Test
    public void testSmallFloat() throws JsonParser.jsonException {
        // Подготовка
        String json = "-0.000001";

        // Выполнение
        Object result = JsonParser.parse(json);

        // Проверки
        assertTrue(result instanceof Double);
        assertEquals(-0.000001, result);
    }


    @Test
    public void testNegativeExponent() throws JsonParser.jsonException {
        Object result = JsonParser.parse("3.2e-2");
        assertTrue(result instanceof Double);
        assertEquals(0.032, result);
    }

    @Test
    public void testUnicodeCharacter() throws JsonParser.jsonException {  // Исправлено имя исключения
        // Правильный JSON-формат с кавычками
        String json = "\"\\u041F\\u0440\\u0438\\u0432\\u0435\\u0442\"";
        Object result = JsonParser.parse(json);

        // Проверка типа перед преобразованием
        assertTrue("Результат должен быть String", result instanceof String);

        String decodedString = (String) result;
        assertEquals("Привет", decodedString);
    }



    @Test
    void testComplexMixedStructure() throws JsonParser.jsonException {
        // Подготовка JSON с более сложной структурой
        String json = "{" +
                "\"metadata\": {\"version\": 1.0, \"active\": true}," +
                "\"coordinates\": [[[1.1, 2.2], [3.3, 4.4]], [[5.5, 6.6], [7.7, 8.8]]]," +
                "\"users\": [" +
                "{\"id\": 101, \"roles\": [\"admin\", \"editor\"], \"settings\": {\"darkMode\": true}}," +
                "{\"id\": 102, \"roles\": [\"viewer\"], \"settings\": {\"darkMode\": false}}" +
                "]," +
                "\"specialValues\": [null, 0, -1, 1e10, \"\\\"escaped\\\"\"]" +
                "}";

        // Выполнение парсинга
        Map<String, Object> result = (Map<String, Object>) JsonParser.parse(json);

        // 1. Проверка метаданных
        Map<?, ?> metadata = (Map<?, ?>) result.get("metadata");
        assertEquals(1.0, metadata.get("version"));
        assertEquals(true, metadata.get("active"));

        // 2. Проверка 3D координат
        List<?> coordinates = (List<?>) result.get("coordinates");
        assertEquals(2, coordinates.size());

        // Проверка первого 2D массива
        List<?> firstPlane = (List<?>) coordinates.get(0);
        List<?> firstRow = (List<?>) firstPlane.get(0);
        assertEquals(1.1, firstRow.get(0));
        assertEquals(2.2, firstRow.get(1));

        // 3. Проверка пользователей
        List<?> users = (List<?>) result.get("users");
        assertEquals(2, users.size());

        // Первый пользователь
        Map<?, ?> firstUser = (Map<?, ?>) users.get(0);
        assertEquals(101, firstUser.get("id"));

        List<?> firstUserRoles = (List<?>) firstUser.get("roles");
        assertEquals(2, firstUserRoles.size());
        assertEquals("admin", firstUserRoles.get(0));

        Map<?, ?> firstUserSettings = (Map<?, ?>) firstUser.get("settings");
        assertEquals(true, firstUserSettings.get("darkMode"));

        // 4. Проверка специальных значений
        List<?> specialValues = (List<?>) result.get("specialValues");
        assertNull(specialValues.get(0));
        assertEquals(0, specialValues.get(1));
        assertEquals(-1, specialValues.get(2));
        assertEquals(1e10, specialValues.get(3));
        assertEquals("\\\"escaped\\\"", specialValues.get(4));
    }

    @Test
    void testNestedNumbers() throws JsonParser.jsonException {
        String json = "{\"small\": 123, \"big\": 3000000000}";

        Map<String, Object> result = (Map<String, Object>) JsonParser.parse(json);

        assertTrue(result.get("small") instanceof Integer);
        assertEquals(123, result.get("small"));

        assertTrue(result.get("big") instanceof Long);
        assertEquals(3000000000L, result.get("big"));
    }


    @Test
    public void testComplexNestedStructure1() throws JsonParser.jsonException {
        // Подготовка
        String json = "{\"data\":{\"data\":[[[1987654323456789,2,3], [{\"val\":1},{\"val\":2}], [true, true, false]], [\"a\", \"b\",\"c\"]]}}";

        // Выполнение
        Map<String, Object> parsed = (Map<String, Object>)JsonParser.parse(json);

        // Проверки
        assertNotNull(parsed);
        assertTrue(parsed.containsKey("data"));

        // Проверка первого уровня вложенности
        Object data = parsed.get("data");
        assertTrue(data instanceof Map);
        Map<String, Object> dataMap = (Map<String, Object>) data;

        // Проверка поля data.data
        assertTrue(dataMap.containsKey("data"));
        Object mainArray = dataMap.get("data");
        assertTrue(mainArray instanceof List);
        List<Object> topLevelList = (List<Object>) mainArray;
        assertEquals(2, topLevelList.size());

        // Проверка первого элемента (массив с тремя элементами)
        Object firstElement = topLevelList.get(0);
        assertTrue(firstElement instanceof List);
        List<Object> firstSubArray = (List<Object>) firstElement;
        assertEquals(3, firstSubArray.size());

        // 1. Проверка числового массива [1,2,3]
        Object numbersArray = firstSubArray.get(0);
        assertTrue(numbersArray instanceof List);
        List<Number> numbers = (List<Number>) numbersArray;
        assertEquals(3, numbers.size());
        assertEquals(1987654323456789L, numbers.get(0).longValue());
        assertEquals(2, numbers.get(1).longValue());
        assertEquals(3, numbers.get(2).longValue());

        // 2. Проверка массива объектов [{"val":1},{"val":2}]
        Object objectsArray = firstSubArray.get(1);
        assertTrue(objectsArray instanceof List);
        List<Map<String, Object>> objects = (List<Map<String, Object>>) objectsArray;
        assertEquals(2, objects.size());
        assertEquals(1, objects.get(0).get("val"));
        assertEquals(2, objects.get(1).get("val"));

        // 3. Проверка boolean массива [true, true, false]
        Object booleansArray = firstSubArray.get(2);
        assertTrue(booleansArray instanceof List);
        List<Boolean> booleans = (List<Boolean>) booleansArray;
        assertEquals(3, booleans.size());
        assertTrue(booleans.get(0));
        assertTrue(booleans.get(1));
        assertFalse(booleans.get(2));

        // Проверка второго элемента основного массива ["a", "b", "c"]
        Object stringsArray = topLevelList.get(1);
        assertTrue(stringsArray instanceof List);
        List<String> strings = (List<String>) stringsArray;
        assertEquals(3, strings.size());
        assertEquals("a", strings.get(0));
        assertEquals("b", strings.get(1));
        assertEquals("c", strings.get(2));
    }


    @Test
    void testVariousCollectionsConversion() throws JsonParser.jsonException {
        // Подготовка JSON с разными типами коллекций
        String json = "{" +
                "\"integers\": [1, 2, 3]," +
                "\"strings\": [\"a\", \"b\", \"c\"]," +
                "\"booleans\": [true, false, true]," +
                "\"mixed\": [1, \"text\", true]" +
                "}";

        CollectionsHolder result = JsonParser.parseToClass(json, CollectionsHolder.class);

        // Проверки
        assertEquals(List.of(1, 2, 3), result.getIntegers());
        assertEquals(List.of("a", "b", "c"), result.getStrings());
        assertEquals(List.of(true, false, true), result.getBooleans());
        assertEquals(List.of(1, "text", true), result.getMixed());
    }

    public static class CollectionsHolder {
        private List<Integer> integers;
        private List<String> strings;
        private List<Boolean> booleans;
        private List<Object> mixed;

        // Геттеры и сеттеры
        public List<Integer> getIntegers() { return integers; }
        public void setIntegers(List<Integer> integers) { this.integers = integers; }
        public List<String> getStrings() { return strings; }
        public void setStrings(List<String> strings) { this.strings = strings; }
        public List<Boolean> getBooleans() { return booleans; }
        public void setBooleans(List<Boolean> booleans) { this.booleans = booleans; }
        public List<Object> getMixed() { return mixed; }
        public void setMixed(List<Object> mixed) { this.mixed = mixed; }
    }


}
