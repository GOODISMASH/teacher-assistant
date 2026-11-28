package ru.osu.assistant.checker;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ru.osu.assistant.ai.LlmClient;
import ru.osu.assistant.ai.LlmException;
import ru.osu.assistant.ai.PromptBuilder;

import java.util.Map;

// Общий родитель для проверок, которым нужна нейросеть (эссе и задачи).
// Здесь один раз написано, как отправить запрос и разобрать ответ в формате JSON,
// поэтому EssayChecker и ProblemChecker не повторяют этот код.
public abstract class AiChecker extends Checker {

    private static final String SYSTEM_ROLE = "Ты - преподаватель вуза, который проверяет работы студентов.";

    private final LlmClient llm;
    private final PromptBuilder prompts;

    protected AiChecker(LlmClient llm, PromptBuilder prompts) {
        this.llm = llm;
        this.prompts = prompts;
    }

    protected String buildPrompt(String templateName, Map<String, String> values) {
        return prompts.build(templateName, values);
    }

    // Отправляет запрос и читает ответ как JSON. scoreField - поле с баллом, без него ответ не годится.
    // Делаем две попытки, потому что иногда нейросеть отвечает не в формате JSON.
    // Если обе попытки не удались, возвращаем null - такую работу нужно проверить вручную.
    protected JsonObject askJson(String prompt, String scoreField) throws LlmException {
        for (int attempt = 1; attempt <= 2; attempt++) {
            // ошибка сети сразу уходит наверх: повторять запрос в этом случае бесполезно
            String answer = llm.ask(SYSTEM_ROLE, prompt);
            try {
                JsonObject json = JsonParser.parseString(cleanJson(answer)).getAsJsonObject();
                json.get(scoreField).getAsDouble();   // проверяем, что балл есть и это число
                return json;
            } catch (RuntimeException e) {
                System.out.println("Попытка " + attempt + ": ответ нейросети не по формату - " + e.getMessage());
            }
        }
        return null;
    }

    // Нейросеть иногда оборачивает JSON в лишний текст: вырезаем всё от первой { до последней }.
    protected String cleanJson(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start == -1 || end < start) {
            throw new IllegalArgumentException("в ответе нет JSON");
        }
        return text.substring(start, end + 1);
    }

    // 10.0 -> "10", 7.5 -> "7.5": так числа в запросе выглядят аккуратнее.
    protected String formatScore(double score) {
        if (score == Math.floor(score)) {
            return String.valueOf((int) score);
        }
        return String.valueOf(score);
    }
}
