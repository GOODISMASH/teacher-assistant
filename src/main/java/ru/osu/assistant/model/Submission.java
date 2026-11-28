package ru.osu.assistant.model;

// Работа студента.
// Вместо фамилии хранится только код работы ("Работа-07"),
// чтобы личные данные студентов не уходили в нейросеть.
public class Submission {

    private int id;
    private int assignmentId;
    private String workCode;
    private String answerText;

    public Submission() {
    }

    public Submission(int assignmentId, String workCode, String answerText) {
        this.assignmentId = assignmentId;
        this.workCode = workCode;
        this.answerText = answerText;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(int assignmentId) {
        this.assignmentId = assignmentId;
    }

    public String getWorkCode() {
        return workCode;
    }

    public void setWorkCode(String workCode) {
        this.workCode = workCode;
    }

    public String getAnswerText() {
        return answerText;
    }

    public void setAnswerText(String answerText) {
        this.answerText = answerText;
    }

    @Override
    public String toString() {
        return workCode;
    }
}
