package ru.osu.assistant.checker;

import ru.osu.assistant.ai.LlmException;
import ru.osu.assistant.model.Assignment;
import ru.osu.assistant.model.AssignmentType;
import ru.osu.assistant.model.CheckResult;
import ru.osu.assistant.model.Submission;

// Абстрактный «проверяющий». Создать объект Checker нельзя - только его наследников:
// TestChecker, EssayChecker и ProblemChecker.
public abstract class Checker {

    // Какой тип заданий проверяет наследник.
    public abstract AssignmentType getType();

    // Главный метод: у каждого наследника своя проверка.
    public abstract CheckResult check(Assignment assignment, Submission submission) throws LlmException;

    // Общий для всех наследников способ собрать результат.
    // Балл не может быть меньше нуля и больше максимума, округляем его до десятых.
    protected CheckResult makeResult(Submission submission, double score, double maxScore,
                                     String comment, boolean byAi) {
        double fixedScore = Math.max(0, Math.min(score, maxScore));
        fixedScore = Math.round(fixedScore * 10) / 10.0;
        return new CheckResult(submission, fixedScore, maxScore, comment, byAi);
    }
}
