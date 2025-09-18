package ru.spbstu.lab.animal;

import ru.spbstu.lab.JsonParser;

import java.lang.reflect.Constructor;
import java.util.List;
import java.util.Map;

public class CatDeserializer implements JsonParser.JsonCustomDeserializer<Cat> {
    private final AnimalPartDeserializer animalPartDeserializer = new AnimalPartDeserializer();

    @Override
    public Cat deserialize(Map<String, Object> jsonMap) throws JsonParser.jsonException {
        try {
            List<Map<String, Object>> partsData = (List<Map<String, Object>>) jsonMap.get("parts");

            Tail tail = (Tail) animalPartDeserializer.deserialize(partsData.get(0));

            Paw[] paws = new Paw[partsData.size() - 1];
            for (int i = 1; i < partsData.size(); i++) {
                paws[i-1] = (Paw) animalPartDeserializer.deserialize(partsData.get(i));
            }

            return createCatWithReflection(tail, paws);
        } catch (Exception e) {
            throw new JsonParser.jsonException("Ошибка десериализации Cat");
        }
    }

    private Cat createCatWithReflection(Tail tail, Paw... paws) throws Exception {
        Constructor<Cat> constructor = Cat.class.getDeclaredConstructor(Tail.class, Paw[].class);
        constructor.setAccessible(true);
        return constructor.newInstance(tail, paws);
    }
}