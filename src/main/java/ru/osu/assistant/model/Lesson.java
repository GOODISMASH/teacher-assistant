package ru.osu.assistant.model;

import java.time.LocalDateTime;

// Занятие, к которому готовится преподаватель.
// Поля закрыты (private), поменять их можно только через сеттеры,
// а сеттеры не пропускают неправильные значения.
public class Lesson {

    private int id;
    private String discipline;
    private String topic;
    private LessonType type;
    private int durationMinutes;
    private int course;
    private LocalDateTime createdAt;

    // Пустой конструктор нужен репозиторию: он создаёт объект и заполняет поля из базы.
    public Lesson() {
        this.createdAt = LocalDateTime.now();
    }

    public Lesson(String discipline, String topic, LessonType type, int durationMinutes, int course) {
        this();
        setDiscipline(discipline);
        setTopic(topic);
        setType(type);
        setDurationMinutes(durationMinutes);
        setCourse(course);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getDiscipline() {
        return discipline;
    }

    public void setDiscipline(String discipline) {
        if (discipline == null || discipline.isBlank()) {
            throw new IllegalArgumentException("Укажите дисциплину");
        }
        this.discipline = discipline.trim();
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("Укажите тему занятия");
        }
        this.topic = topic.trim();
    }

    public LessonType getType() {
        return type;
    }

    public void setType(LessonType type) {
        if (type == null) {
            throw new IllegalArgumentException("Выберите тип занятия");
        }
        this.type = type;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        if (durationMinutes < 10 || durationMinutes > 480) {
            throw new IllegalArgumentException("Длительность занятия должна быть от 10 до 480 минут");
        }
        this.durationMinutes = durationMinutes;
    }

    public int getCourse() {
        return course;
    }

    public void setCourse(int course) {
        if (course < 1 || course > 6) {
            throw new IllegalArgumentException("Курс должен быть от 1 до 6");
        }
        this.course = course;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return discipline + ". " + topic + " (" + type.getTitle() + ", " + course + " курс)";
    }
}
