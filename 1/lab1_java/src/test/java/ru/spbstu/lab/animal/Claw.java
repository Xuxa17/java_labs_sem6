package ru.spbstu.lab.animal;

public class Claw extends AnimalPart {
    public Claw() {
        name = "claw";
    }
    @Override
    public String getName() {
        return "Sharp claw";
    }
}