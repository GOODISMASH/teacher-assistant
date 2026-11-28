package ru.osu.assistant.checker;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import ru.osu.assistant.ai.LlmClient;
import ru.osu.assistant.ai.LlmException;
import ru.osu.assistant.ai.PromptBuilder;
import ru.osu.assistant.model.Assignment;
import ru.osu.assistant.model.AssignmentType;
import ru.osu.assistant.model.CheckResult;
import ru.osu.assistant.model.Submission;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Проверка эссе нейросетью по критериям, которые задал преподаватель,
// например: «раскрытие темы - 4 балла, аргументация - 3, грамотность - 3».
public class EssayChecker extends AiChecker {

    public EssayChecker(LlmClient llm, PromptBuilder prompts) {
        super(llm, prompts);
    }

    @Override
    public AssignmentType getType() {
        return AssignmentType.ESSAY;
    }

    @Override
    public CheckResult check(Assignment assignment, Submission submission) throws LlmException {
        // если тему эссе не написали отдельно, берём название задания
        String topic = assignment.getTaskText().isBlank() ? assignment.getTitle() : assignment.getTaskText();

        Map<String, String> values = new HashMap<>();
        values.put("topic", topic);
        values.put("criteria", assignment.getReference());
        values.put("maxScore", formatScore(assignment.getMaxScore()));
        values.put("answer", submission.getAnswerText());

        JsonObject json = askJson(buildPrompt("essay_check", values), "total");
        if (json == null) {
            return makeResult(submission, 0, assignment.getMaxScore(),
                    "Нужна ручная проверка: нейросеть дважды ответила не по формату", true);
        }

        String comment = json.has("comment") ? json.get("comment").getAsString() : "";
        // баллы по критериям дописываем к комментарию, чтобы было видно, из чего сложилась оценка
        if (json.has("scores") && json.get("scores").isJsonObject()) {
            List<String> parts = new ArrayList<>();
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("scores").entrySet()) {
                parts.add(entry.getKey() + " - " + entry.getValue().toString().replace("\"", ""));
            }
            comment = comment + " (по критериям: " + String.join("; ", parts) + ")";
        }
        double total = json.get("total").getAsDouble();
        return makeResult(submission, total, assignment.getMaxScore(), comment, true);
    }
}
