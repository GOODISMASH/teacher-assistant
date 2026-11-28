package ru.osu.assistant.checker;

import org.springframework.stereotype.Component;
import ru.osu.assistant.ai.LlmClient;
import ru.osu.assistant.ai.PromptBuilder;
import ru.osu.assistant.model.AssignmentType;

// Фабрика: по типу задания создаёт нужного наследника Checker.
// Тот, кто вызывает фабрику, получает просто Checker и не думает, какой это класс.
@Component
public class CheckerFactory {

    private final LlmClient llm;
    private final PromptBuilder prompts;

    public CheckerFactory(LlmClient llm, PromptBuilder prompts) {
        this.llm = llm;
        this.prompts = prompts;
    }

    public Checker create(AssignmentType type) {
        switch (type) {
            case TEST:
                return new TestChecker();
            case ESSAY:
                return new EssayChecker(llm, prompts);
            case PROBLEM:
                return new ProblemChecker(llm, prompts);
            default:
                throw new IllegalArgumentException("Неизвестный тип задания: " + type);
        }
    }
}
