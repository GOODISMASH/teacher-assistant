package ru.osu.assistant.checker;

import ru.osu.assistant.model.Assignment;
import ru.osu.assistant.model.AssignmentType;
import ru.osu.assistant.model.CheckResult;
import ru.osu.assistant.model.Submission;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Проверка теста без нейросети: сверяем ответы студента с ключом.
// Ключ и ответы записываются одинаково: "1-А; 2-В; 3-Б" (можно и каждый с новой строки).
public class TestChecker extends Checker {

    @Override
    public AssignmentType getType() {
        return AssignmentType.TEST;
    }

    @Override
    public CheckResult check(Assignment assignment, Submission submission) {
        Map<String, String> key = parseAnswers(assignment.getReference());
        Map<String, String> answers = parseAnswers(submission.getAnswerText());
        if (key.isEmpty()) {
            return makeResult(submission, 0, assignment.getMaxScore(),
                    "Ключ теста не распознан. Формат ключа: 1-А; 2-В; 3-Б", false);
        }

        int correct = 0;
        List<String> wrongNumbers = new ArrayList<>();
        for (Map.Entry<String, String> entry : key.entrySet()) {
            String studentAnswer = answers.get(entry.getKey());   // null, если на вопрос нет ответа
            if (entry.getValue().equals(studentAnswer)) {
                correct++;
            } else {
                wrongNumbers.add(entry.getKey());
            }
        }

        // баллы пропорциональны числу верных ответов
        double score = assignment.getMaxScore() * correct / key.size();
        String comment = "Верных ответов: " + correct + " из " + key.size();
        if (!wrongNumbers.isEmpty()) {
            comment += ". Ошибки в вопросах: " + String.join(", ", wrongNumbers);
        }
        return makeResult(submission, score, assignment.getMaxScore(), comment, false);
    }

    // Разбирает строку "1-А; 2-В; 3-Б" в словарь: номер вопроса -> ответ.
    private Map<String, String> parseAnswers(String text) {
        Map<String, String> result = new LinkedHashMap<>();   // LinkedHashMap помнит порядок вопросов
        for (String part : text.split("[;\n]")) {
            String[] pair = part.split("-");
            if (pair.length == 2) {
                result.put(pair[0].trim(), pair[1].trim().toUpperCase());
            }
        }
        return result;
    }
}
