package ru.osu.assistant.model;

import java.time.LocalDateTime;

// Результат проверки одной работы: балл и комментарий.
public class CheckResult {

    private int id;
    private Submission submission;
    private double score;
    private double maxScore;
    private String comment;
    private boolean checkedByAi;   // true - балл поставлен с помощью нейросети
    private LocalDateTime checkedAt;

    public CheckResult() {
        this.checkedAt = LocalDateTime.now();
    }

    public CheckResult(Submission submission, double score, double maxScore, String comment, boolean checkedByAi) {
        this();
        this.submission = submission;
        this.score = score;
        this.maxScore = maxScore;
        this.comment = comment;
        this.checkedByAi = checkedByAi;
    }

    // Процент от максимального балла - нужен для статистики.
    public double getPercent() {
        if (maxScore == 0) {
            return 0;
        }
        return score * 100 / maxScore;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Submission getSubmission() {
        return submission;
    }

    public void setSubmission(Submission submission) {
        this.submission = submission;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }

    public double getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(double maxScore) {
        this.maxScore = maxScore;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public boolean isCheckedByAi() {
        return checkedByAi;
    }

    public void setCheckedByAi(boolean checkedByAi) {
        this.checkedByAi = checkedByAi;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }

    public void setCheckedAt(LocalDateTime checkedAt) {
        this.checkedAt = checkedAt;
    }

    @Override
    public String toString() {
        return submission.getWorkCode() + ": " + score + " из " + maxScore;
    }
}
