package ru.osu.assistant.checker;

import com.google.gson.JsonObject;
import ru.osu.assistant.ai.LlmClient;
import ru.osu.assistant.ai.LlmException;
import ru.osu.assistant.ai.PromptBuilder;
import ru.osu.assistant.model.Assignment;
import ru.osu.assistant.model.AssignmentType;
import ru.osu.assistant.model.CheckResult;
import ru.osu.assistant.model.Submission;

import java.util.HashMap;
import java.util.Map;

// Проверка задачи: итоговый ответ сверяем с эталоном сами,
// а ход решения оценивает и комментирует нейросеть.
public class ProblemChecker extends AiChecker {

    public ProblemChecker(LlmClient llm, PromptBuilder prompts) {
        super(llm, prompts);
    }

    @Override
    public AssignmentType getType() {
        return AssignmentType.PROBLEM;
    }

    @Override
    public CheckResult check(Assignment assignment, Submission submission) throws LlmException {
        String studentAnswer = findFinalAnswer(submission.getAnswerText());
        String student = normalize(studentAnswer);
        String expected = normalize(assignment.getReference());
        // ответы «7» и «x = 7» считаем одинаковыми
        boolean answerCorrect = student.equals(expected) || student.endsWith("=" + expected);

        Map<String, String> values = new HashMap<>();
        values.put("task", assignment.getTaskText());
        values.put("reference", assignment.getReference());
        values.put("maxScore", formatScore(assignment.getMaxScore()));
        values.put("answer", submission.getAnswerText());
        JsonObject json = askJson(buildPrompt("problem_check", values), "score");

        double score;
        if (answerCorrect) {
            score = assignment.getMaxScore();
        } else if (json != null) {
            // ответ неверный: за ход решения можно получить не больше половины баллов
            score = Math.min(json.get("score").getAsDouble(), assignment.getMaxScore() / 2);
        } else {
            score = 0;
        }

        String comment;
        if (answerCorrect) {
            comment = "Ответ верный.";
        } else {
            comment = "Ответ неверный: «" + studentAnswer + "», ожидалось «" + assignment.getReference() + "».";
        }
        if (json == null) {
            comment = comment + " Ход решения нужно проверить вручную.";
        } else if (json.has("comment")) {
            comment = comment + " " + json.get("comment").getAsString();
        }
        return makeResult(submission, score, assignment.getMaxScore(), comment, json != null);
    }

    // Итоговым ответом считаем строку, которая начинается со слова «Ответ».
    // Если такой строки нет, берём последнюю строку решения.
    private String findFinalAnswer(String text) {
        String[] lines = text.trim().split("\n");
        for (int i = lines.length - 1; i >= 0; i--) {   // идём с конца: ответ обычно внизу
            String line = lines[i].trim();
            if (line.toLowerCase().startsWith("ответ")) {
                return line.substring("ответ".length()).replace(":", "").trim();
            }
        }
        return lines[lines.length - 1].trim();
    }

    // Приводим ответ к одному виду: маленькие буквы, без пробелов, точка вместо запятой, без точки в конце.
    private String normalize(String answer) {
        String result = answer.toLowerCase().replace(" ", "").replace(",", ".");
        if (result.endsWith(".")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
}
