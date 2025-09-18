package ru.spbstu.lab.animal;

import ru.spbstu.lab.JsonParser;

import java.util.Map;

class AnimalPartDeserializer implements JsonParser.JsonCustomDeserializer<AnimalPart> {
    @Override
    public AnimalPart deserialize(Map<String, Object> jsonMap) throws JsonParser.jsonException {
        String name = (String) jsonMap.get("name");

        if ("Pretty fluffy tail".equals(name)) {
            return new Tail();
        } else if ("paw".equals(name)) {
            return new PawDeserializer().deserialize(jsonMap);
        }

        throw new JsonParser.jsonException("Неизвестный AnimalPart тип: " + name);
    }
}