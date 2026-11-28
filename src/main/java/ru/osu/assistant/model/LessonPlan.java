package ru.osu.assistant.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// План занятия, который подготовила нейросеть.
public class LessonPlan {

    private int id;
    private Lesson lesson;
    private String text;
    private double generationSeconds;   // сколько секунд ждали ответ нейросети
    private int rating;                 // оценка преподавателя 1-5, 0 - ещё не оценён
    private LocalDateTime createdAt;

    public LessonPlan() {
        this.createdAt = LocalDateTime.now();
    }

    public LessonPlan(Lesson lesson, String text, double generationSeconds) {
        this();
        this.lesson = lesson;
        this.text = text;
        this.generationSeconds = generationSeconds;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Lesson getLesson() {
        return lesson;
    }

    public void setLesson(Lesson lesson) {
        this.lesson = lesson;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public double getGenerationSeconds() {
        return generationSeconds;
    }

    public void setGenerationSeconds(double generationSeconds) {
        this.generationSeconds = generationSeconds;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        if (rating < 0 || rating > 5) {
            throw new IllegalArgumentException("Оценка должна быть от 1 до 5");
        }
        this.rating = rating;
    }

    public boolean isRated() {
        return rating > 0;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // Так план выглядит в списке «Последние планы»: тема и дата создания.
    @Override
    public String toString() {
        return lesson.getTopic() + "  ·  " + createdAt.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
    }
}
