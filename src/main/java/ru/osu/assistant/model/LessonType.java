package ru.osu.assistant.model;

// Тип занятия. У каждого значения есть русское название для окна.
public enum LessonType {

    SEMINAR("Семинар"),
    PRACTICE("Практическое занятие"),
    LAB("Лабораторная работа");

    private final String title;

    LessonType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    // Выпадающий список (ComboBox) показывает объект через toString(),
    // поэтому вместо SEMINAR пользователь увидит «Семинар».
    @Override
    public String toString() {
        return title;
    }
}
