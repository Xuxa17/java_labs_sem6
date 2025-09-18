package ru.spbstu.lab;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.*;

public class JsonParser {
    private static final Map<Class<?>, JsonCustomDeserializer<?>> customDeserializers = new HashMap<>();

    private JsonParser() {}

    private static String parseString(String token) {
        // Удаляем окружающие кавычки
        String str = token.substring(1, token.length() - 1);

        // Обрабатываем Unicode-экранирование
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '\\' && i + 1 < str.length() && str.charAt(i + 1) == 'u') {
                // Обрабатываем uXXXX
                String hex = str.substring(i + 2, i + 6);
                sb.append((char) Integer.parseInt(hex, 16));
                i += 5;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }


    public static <T> void registerCustomDeserializer(Class<T> clazz, JsonCustomDeserializer<T> deserializer) {
        customDeserializers.put(clazz, deserializer);
    }

    public static Object parse(String jsonString) throws jsonException {
        JsonTokenizer tokenizer = new JsonTokenizer(jsonString);
        String token = tokenizer.nextToken();
        if (token.equals("{")) return parseObject(tokenizer);
        if (token.equals("[")) return parseArray(tokenizer);
        return parseValue(tokenizer, token);
    }

    private static Map<String, Object> parseObject(JsonTokenizer tokenizer) throws jsonException {
        Map<String, Object> map = new LinkedHashMap<>();
        while (true) {
            String key = tokenizer.nextToken();
            if (key.equals("}")) break;
            if (key.equals(",")) {
                key = tokenizer.nextToken();
            }

            if (!key.startsWith("\"")) {
                throw new jsonException("Expected string key in object");
            }
            key = key.substring(1, key.length() - 1);

            tokenizer.expectNextToken(":");
            Object value = parseValue(tokenizer, tokenizer.nextToken());
            map.put(key, value);
        }
        return map;
    }

    private static List<Object> parseArray(JsonTokenizer tokenizer) throws jsonException {
        List<Object> list = new ArrayList<>();
        while (true) {
            String token = tokenizer.nextToken();
            if (token.equals("]")) break;
            if (token.equals(",")) continue;

            list.add(parseValue(tokenizer, token));
        }
        return list;
    }

    private static Object parseValue(JsonTokenizer tokenizer, String token) throws jsonException {
        if (token.equals("{")) return parseObject(tokenizer);
        if (token.equals("[")) return parseArray(tokenizer);
        if (token.equals("true")) return true;
        if (token.equals("false")) return false;
        if (token.equals("null")) return null;
        if (token.startsWith("\"")) {
            return parseString(token);
        }

        // Number handling
        try {
            if (token.contains(".") || token.contains("e") || token.contains("E")) {
                return Double.parseDouble(token);
            } else {
                long longValue = Long.parseLong(token);

                // Если число влезает в Integer - возвращаем Integer
                if (longValue >= Integer.MIN_VALUE && longValue <= Integer.MAX_VALUE) {
                    return (int) longValue;
                }
                return longValue;
            }
        } catch (NumberFormatException e) {
            throw new jsonException("Invalid number format: " + token);
        }
    }

    public static <T> T parseToClass(String jsonString, Class<T> clazz) throws jsonException {
        Object result = parse(jsonString);
        if (!(result instanceof Map)) {
            throw new jsonException("Expected JSON object for class mapping");
        }
        return convertMapToClass((Map<String, Object>) result, clazz);
    }


    @SuppressWarnings("unchecked")
    private static <T> T convertMapToClass(Map<String, Object> map, Class<T> clazz) throws jsonException {
        try {
            if (customDeserializers.containsKey(clazz)) {
                return ((JsonCustomDeserializer<T>) customDeserializers.get(clazz)).deserialize(map);
            }

            T instance = clazz.getDeclaredConstructor().newInstance();
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                try {
                    Field field = getField(clazz, entry.getKey());
                    if (field != null) {
                        field.setAccessible(true);
                        Object value = convertValueForField(entry.getValue(), field);
                        field.set(instance, value);
                    }
                } catch (IllegalAccessException e) {
                    throw new jsonException("Failed to set field value: " + e.getMessage());
                }
            }
            return instance;
        } catch (Exception e) {
            throw new jsonException("Failed to map JSON to class " + clazz.getSimpleName() + ": " + e.getMessage());
        }
    }

    private static Object convertValueForField(Object value, Field field) throws jsonException {
        if (value == null) return null;

        Class<?> fieldType = field.getType();

        // Handle numbers properly
        if (value instanceof Number) {
            Number number = (Number) value;
            if (fieldType == Integer.class || fieldType == int.class) {
                return number.intValue();
            } else if (fieldType == Long.class || fieldType == long.class) {
                return number.longValue();
            } else if (fieldType == Double.class || fieldType == double.class) {
                return number.doubleValue();
            } else if (fieldType == Float.class || fieldType == float.class) {
                return number.floatValue();
            } else if (fieldType == Short.class || fieldType == short.class) {
                return number.shortValue();
            } else if (fieldType == Byte.class || fieldType == byte.class) {
                return number.byteValue();
            }
        }

        if (value instanceof Map) {
            return convertMapToClass((Map<String, Object>) value, field.getType());
        }

        if (value instanceof List) {
            return convertListForField((List<?>) value, field);
        }

        return value;
    }

    private static List<?> convertListForField(List<?> list, Field field) throws jsonException {
        Type genericType = field.getGenericType();
        if (!(genericType instanceof ParameterizedType)) return list;

        Class<?> elementType = (Class<?>) ((ParameterizedType) genericType).getActualTypeArguments()[0];
        List<Object> result = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map) {
                result.add(convertMapToClass((Map<String, Object>) item, elementType));
            } else {
                // Handle number conversion for list elements
                if (item instanceof Number && Number.class.isAssignableFrom(elementType)) {
                    Number num = (Number) item;
                    if (elementType == Integer.class) {
                        item = num.intValue();
                    } else if (elementType == Long.class) {
                        item = num.longValue();
                    } else if (elementType == Double.class) {
                        item = num.doubleValue();
                    }
                }
                result.add(item);
            }
        }
        return result;
    }


    public static String toJson(Object object) throws jsonException {
        try {
            return serialize(object);
        } catch (IllegalAccessException e) {
            throw new jsonException("Serialization failed: " + e.getMessage());
        }
    }

    private static String serialize(Object object) throws IllegalAccessException {
        if (object == null) return "null";
        if (object instanceof String) return "\"" + escapeString((String) object) + "\"";
        if (object instanceof Number || object instanceof Boolean) return object.toString();
        if (object instanceof Map) return serializeMap((Map<?, ?>) object);
        if (object instanceof Collection) return serializeCollection((Collection<?>) object);
        return serializeObject(object);
    }

    private static String serializeMap(Map<?, ?> map) throws IllegalAccessException {
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!first) json.append(",");
            json.append("\"").append(escapeString(entry.getKey().toString())).append("\":")
                    .append(serialize(entry.getValue()));
            first = false;
        }
        return json.append("}").toString();
    }

    private static String serializeCollection(Collection<?> collection) throws IllegalAccessException {
        StringBuilder json = new StringBuilder("[");
        boolean first = true;
        for (Object item : collection) {
            if (!first) json.append(",");
            json.append(serialize(item));
            first = false;
        }
        return json.append("]").toString();
    }

    private static String serializeObject(Object object) throws IllegalAccessException {
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Field field : getAllFields(object.getClass())) {
            field.setAccessible(true);
            if (!first) json.append(",");
            json.append("\"").append(escapeString(field.getName())).append("\":")
                    .append(serialize(field.get(object)));
            first = false;
        }
        return json.append("}").toString();
    }

    private static String escapeString(String str) {
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static List<Field> getAllFields(Class<?> clazz) {
        List<Field> fields = new ArrayList<>();
        while (clazz != null && clazz != Object.class) {
            fields.addAll(Arrays.asList(clazz.getDeclaredFields()));
            clazz = clazz.getSuperclass();
        }
        return fields;
    }

    private static Field getField(Class<?> clazz, String name) {
        try {
            return clazz.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            Class<?> superClass = clazz.getSuperclass();
            if (superClass != null && superClass != Object.class) {
                return getField(superClass, name);
            }
            return null;
        }
    }

    public static class jsonException extends Exception {
        public jsonException(String message) {
            super(message);
        }
    }

    public interface JsonCustomDeserializer<T> {
        T deserialize(Map<String, Object> jsonMap) throws jsonException;
    }

    public static void clearCustomDeserializers() {
        customDeserializers.clear();
    }

    private static final class JsonTokenizer {
        private final String json;
        private int pos;

        public JsonTokenizer(String json) {
            this.json = json;
        }

        public String nextToken() {
            skipWhitespace();
            if (pos >= json.length()) throw new IllegalArgumentException("Unexpected end of JSON");

            char ch = json.charAt(pos++);
            switch (ch) {
                case '{': case '}': case '[': case ']': case ':': case ',':
                    return String.valueOf(ch);
                case '"': return parseString();
                default:
                    if (ch == '-' || Character.isDigit(ch)) return parseNumber(ch);
                    if (ch == 't' || ch == 'f' || ch == 'n') return parseLiteral(ch);
                    throw new IllegalArgumentException("Invalid character: " + ch);
            }
        }

        public void expectNextToken(String expected) {
            String token = nextToken();
            if (!token.equals(expected)) {
                throw new IllegalArgumentException("Expected " + expected + " but found " + token);
            }
        }

        private String parseString() {
            StringBuilder sb = new StringBuilder("\"");
            while (pos < json.length()) {
                char ch = json.charAt(pos++);
                sb.append(ch);
                if (ch == '"' && json.charAt(pos-2) != '\\') break;
            }
            return sb.toString();
        }

        private String parseNumber(char firstChar) {
            StringBuilder sb = new StringBuilder().append(firstChar);
            while (pos < json.length()) {
                char ch = json.charAt(pos);
                if (Character.isDigit(ch) || ch == '.' || ch == 'e' || ch == 'E' || ch == '+' || ch == '-') {
                    sb.append(ch);
                    pos++;
                } else {
                    break;
                }
            }
            return sb.toString();
        }

        private String parseLiteral(char firstChar) {
            StringBuilder sb = new StringBuilder().append(firstChar);
            String remaining;
            if (firstChar == 't') remaining = "rue";
            else if (firstChar == 'f') remaining = "alse";
            else if (firstChar == 'n') remaining = "ull";
            else throw new IllegalArgumentException("Invalid literal");

            for (int i = 0; i < remaining.length() && pos < json.length(); i++) {
                sb.append(json.charAt(pos++));
            }
            return sb.toString();
        }

        private void skipWhitespace() {
            while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) {
                pos++;
            }
        }
    }
}
