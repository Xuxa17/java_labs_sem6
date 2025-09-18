package ru.spbstu.lab.animal;

import ru.spbstu.lab.JsonParser;

import java.lang.reflect.Constructor;
import java.util.*;

public class PawDeserializer implements JsonParser.JsonCustomDeserializer<Paw> {
    @Override
    public Paw deserialize(Map<String, Object> jsonMap) throws JsonParser.jsonException {
        try {
            boolean isFront = (Boolean) jsonMap.get("isFront");
            List<Map<String, Object>> clawsData = (List<Map<String, Object>>) jsonMap.get("claws");

            Claw[] claws = new Claw[clawsData.size()];
            for (int i = 0; i < clawsData.size(); i++) {
                claws[i] = new Claw();
            }

            return createPawWithReflection(isFront, claws);
        } catch (Exception e) {
            throw new JsonParser.jsonException("Ошибка десериализации Paw");
        }
    }

    private Paw createPawWithReflection(boolean isFront, Claw... claws) throws Exception {
        Constructor<Paw> constructor = Paw.class.getDeclaredConstructor(
                boolean.class, Claw[].class
        );
        constructor.setAccessible(true);
        return constructor.newInstance(isFront, claws);
    }
}