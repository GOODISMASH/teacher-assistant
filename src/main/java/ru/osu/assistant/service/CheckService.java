package ru.osu.assistant.service;

import org.springframework.stereotype.Service;
import ru.osu.assistant.ai.LlmException;
import ru.osu.assistant.checker.Checker;
import ru.osu.assistant.checker.CheckerFactory;
import ru.osu.assistant.model.Assignment;
import ru.osu.assistant.model.CheckResult;
import ru.osu.assistant.model.Submission;
import ru.osu.assistant.repository.CheckRepository;

import java.util.ArrayList;
import java.util.List;

// Сценарий «Проверить работы»: сохранить задание, проверить каждую работу и сохранить результаты.
@Service
public class CheckService {

    private final CheckerFactory factory;
    private final CheckRepository repository;

    public CheckService(CheckerFactory factory, CheckRepository repository) {
        this.factory = factory;
        this.repository = repository;
    }

    public List<CheckResult> checkAll(Assignment assignment, List<String> answers) throws LlmException {
        repository.saveAssignment(assignment);

        // Фабрика вернёт TestChecker, EssayChecker или ProblemChecker,
        // но здесь это просто Checker - вызов check() сработает для любого из них.
        Checker checker = factory.create(assignment.getType());

        List<CheckResult> results = new ArrayList<>();
        int number = 1;
        for (String answer : answers) {
            Submission submission = new Submission(assignment.getId(), makeWorkCode(number), answer);
            repository.saveSubmission(submission);

            CheckResult result = checker.check(assignment, submission);
            repository.save(result);
            results.add(result);
            number++;
        }
        return results;
    }

    // Ответы студентов вставляются одним текстом, работы отделяются строкой из трёх дефисов "---".
    public List<String> splitAnswers(String allAnswers) {
        List<String> works = new ArrayList<>();
        for (String part : allAnswers.split("---")) {
            if (!part.isBlank()) {
                works.add(part.trim());
            }
        }
        if (works.isEmpty()) {
            throw new IllegalArgumentException("Вставьте хотя бы одну работу студента");
        }
        return works;
    }

    // Работы обозначаем кодом, а не фамилией: "Работа-01", "Работа-02"...
    private String makeWorkCode(int number) {
        return String.format("Работа-%02d", number);
    }
}
