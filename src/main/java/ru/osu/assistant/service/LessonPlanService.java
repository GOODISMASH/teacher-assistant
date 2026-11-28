package ru.osu.assistant.service;

import org.springframework.stereotype.Service;
import ru.osu.assistant.ai.LlmClient;
import ru.osu.assistant.ai.LlmException;
import ru.osu.assistant.ai.PromptBuilder;
import ru.osu.assistant.model.Lesson;
import ru.osu.assistant.model.LessonPlan;
import ru.osu.assistant.repository.LessonRepository;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

// Сценарий «Сгенерировать план занятия» и работа с сохранёнными планами.
@Service
public class LessonPlanService {

    private final LlmClient llm;
    private final PromptBuilder prompts;
    private final LessonRepository repository;
    private final MetricsService metrics;

    // Все нужные объекты Spring передаст сюда сам (внедрение зависимостей через конструктор).
    public LessonPlanService(LlmClient llm, PromptBuilder prompts, LessonRepository repository,
                             MetricsService metrics) {
        this.llm = llm;
        this.prompts = prompts;
        this.repository = repository;
        this.metrics = metrics;
    }

    public LessonPlan generatePlan(Lesson lesson) throws LlmException {
        long start = metrics.startTimer();

        Map<String, String> values = new HashMap<>();
        values.put("discipline", lesson.getDiscipline());
        values.put("topic", lesson.getTopic());
        values.put("lessonType", lesson.getType().getTitle());
        values.put("duration", String.valueOf(lesson.getDurationMinutes()));
        values.put("course", String.valueOf(lesson.getCourse()));
        String prompt = prompts.build("lesson_plan", values);

        String text = llm.ask("Ты - опытный преподаватель вуза.", prompt);
        double seconds = metrics.stopTimer(start);

        // занятие сохраняем только после ответа нейросети, чтобы при ошибке не было пустых записей
        repository.save(lesson);
        LessonPlan plan = new LessonPlan(lesson, text.trim(), seconds);
        repository.savePlan(plan);
        return plan;
    }

    public LessonPlan getPlan(int id) {
        return repository.findPlanById(id);
    }

    public void ratePlan(int planId, int rating) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Оценка должна быть от 1 до 5");
        }
        repository.updatePlanRating(planId, rating);
    }

    public Lesson getLesson(int id) {
        return repository.findById(id);
    }

    public List<Lesson> getAllLessons() {
        return repository.findAll();
    }

    // Планы для истории: если выбрана дисциплина - только её планы, новые сверху.
    public List<LessonPlan> getPlans(String discipline) {
        return repository.findAllPlans().stream()
                .filter(plan -> discipline == null || discipline.isBlank()
                        || plan.getLesson().getDiscipline().equals(discipline))
                .sorted(Comparator.comparing(LessonPlan::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    // Несколько последних планов для вкладки «План занятия».
    public List<LessonPlan> getRecentPlans(int count) {
        return getPlans(null).stream()
                .limit(count)
                .collect(Collectors.toList());
    }

    // Список дисциплин без повторов и по алфавиту - для фильтра в истории.
    public Set<String> getDisciplines() {
        Set<String> disciplines = new TreeSet<>();
        for (Lesson lesson : repository.findAll()) {
            disciplines.add(lesson.getDiscipline());
        }
        return disciplines;
    }
}
