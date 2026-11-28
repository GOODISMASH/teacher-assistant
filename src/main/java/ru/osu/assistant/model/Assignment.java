package ru.osu.assistant.model;

// Задание, работы по которому проверяет программа.
// В поле reference лежит эталон, и он зависит от типа задания:
// для теста - ключ "1-А; 2-В; 3-Б", для эссе - критерии с баллами, для задачи - правильный ответ.
public class Assignment {

    private int id;
    private String title;
    private AssignmentType type;
    private String taskText;
    private String reference;
    private double maxScore;

    public Assignment() {
    }

    public Assignment(String title, AssignmentType type, String taskText, String reference, double maxScore) {
        setTitle(title);
        setType(type);
        setTaskText(taskText);
        setReference(reference);
        setMaxScore(maxScore);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Укажите название задания");
        }
        this.title = title.trim();
    }

    public AssignmentType getType() {
        return type;
    }

    public void setType(AssignmentType type) {
        if (type == null) {
            throw new IllegalArgumentException("Выберите тип задания");
        }
        this.type = type;
    }

    public String getTaskText() {
        return taskText;
    }

    public void setTaskText(String taskText) {
        // у теста текст задания может быть пустым, поэтому вместо null храним пустую строку
        this.taskText = taskText == null ? "" : taskText.trim();
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("Укажите эталон: ключ, критерии или правильный ответ");
        }
        this.reference = reference.trim();
    }

    public double getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(double maxScore) {
        if (maxScore <= 0 || maxScore > 100) {
            throw new IllegalArgumentException("Максимальный балл должен быть больше 0 и не больше 100");
        }
        this.maxScore = maxScore;
    }

    @Override
    public String toString() {
        return type.getTitle() + ": " + title + " (макс. " + maxScore + " б.)";
    }
}
