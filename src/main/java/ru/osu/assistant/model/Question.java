package ru.osu.assistant.model;

// Вопрос для семинара и оценка, которую ему поставил преподаватель.
public class Question {

    private int id;
    private int lessonId;   // к какому занятию относится вопрос
    private String text;
    private int rating;     // 1-5, 0 - ещё нет оценки

    public Question() {
    }

    public Question(int lessonId, String text) {
        this.lessonId = lessonId;
        this.text = text;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getLessonId() {
        return lessonId;
    }

    public void setLessonId(int lessonId) {
        this.lessonId = lessonId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        if (rating < 0 || rating > 5) {
            throw new IllegalArgumentException("Оценка вопроса должна быть от 1 до 5");
        }
        this.rating = rating;
    }

    public boolean isRated() {
        return rating > 0;
    }

    @Override
    public String toString() {
        return text;
    }
}
