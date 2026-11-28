package ru.osu.assistant.model;

// Типы заданий, которые умеет проверять программа.
public enum AssignmentType {

    TEST("Тест"),
    ESSAY("Эссе"),
    PROBLEM("Задача");

    private final String title;   // русское название для окна

    AssignmentType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    // Так тип задания выглядит в выпадающем списке на вкладке «Проверка работ».
    @Override
    public String toString() {
        return title;
    }
}
