package ru.osu.assistant.service;

import org.springframework.stereotype.Service;
import ru.osu.assistant.ai.LlmClient;
import ru.osu.assistant.ai.LlmException;
import ru.osu.assistant.ai.PromptBuilder;
import ru.osu.assistant.model.Lesson;
import ru.osu.assistant.model.Question;
import ru.osu.assistant.repository.QuestionRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Вопросы для семинара: генерация, оценки преподавателя, чтение из базы.
@Service
public class QuestionService {

    private final LlmClient llm;
    private final PromptBuilder prompts;
    private final QuestionRepository repository;

    public QuestionService(LlmClient llm, PromptBuilder prompts, QuestionRepository repository) {
        this.llm = llm;
        this.prompts = prompts;
        this.repository = repository;
    }

    public List<Question> generateQuestions(Lesson lesson, int count) throws LlmException {
        if (lesson == null) {
            throw new IllegalArgumentException("Занятие не найдено");
        }
        if (count < 1 || count > 15) {
            throw new IllegalArgumentException("Количество вопросов должно быть от 1 до 15");
        }
        Map<String, String> values = new HashMap<>();
        values.put("discipline", lesson.getDiscipline());
        values.put("topic", lesson.getTopic());
        values.put("course", String.valueOf(lesson.getCourse()));
        values.put("count", String.valueOf(count));

        String answer = llm.ask("Ты - опытный преподаватель вуза.", prompts.build("questions", values));
        List<Question> questions = parseQuestions(answer, lesson.getId(), count);
        if (questions.isEmpty()) {
            throw new LlmException("Нейросеть вернула вопросы в непонятном виде, попробуйте ещё раз");
        }
        repository.saveAll(questions);
        return questions;
    }

    // Нейросеть присылает нумерованный список "1. Текст вопроса". Делим ответ на строки
    // и оставляем только строки, которые начинаются с номера.
    private List<Question> parseQuestions(String text, int lessonId, int count) {
        List<Question> questions = new ArrayList<>();
        for (String line : text.split("\n")) {
            line = line.trim();
            if (line.matches("\\d+[.)].*")) {
                String questionText = line.replaceFirst("\\d+[.)]\\s*", "");
                questions.add(new Question(lessonId, questionText));
            }
            if (questions.size() == count) {
                break;
            }
        }
        return questions;
    }

    public List<Question> getQuestions(int lessonId) {
        return repository.findByLessonId(lessonId);
    }

    // Сохраняет оценки: ключ словаря - id вопроса, значение - оценка от 1 до 5.
    public void saveRatings(Map<Integer, Integer> ratings) {
        for (Map.Entry<Integer, Integer> entry : ratings.entrySet()) {
            int rating = entry.getValue();
            if (rating >= 1 && rating <= 5) {
                repository.updateRating(entry.getKey(), rating);
            }
        }
    }
}
