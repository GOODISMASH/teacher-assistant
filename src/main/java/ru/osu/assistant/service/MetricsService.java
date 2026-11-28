package ru.osu.assistant.service;

import org.springframework.stereotype.Service;
import ru.osu.assistant.model.AssignmentType;
import ru.osu.assistant.model.CheckResult;
import ru.osu.assistant.model.LessonPlan;
import ru.osu.assistant.model.Question;
import ru.osu.assistant.repository.CheckRepository;
import ru.osu.assistant.repository.LessonRepository;
import ru.osu.assistant.repository.QuestionRepository;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Замер времени и подсчёт показателей, по которым проверяются критерии полезности.
@Service
public class MetricsService {

    public static final int MAX_GENERATION_SECONDS = 180;   // критерий 1: план не дольше 3 минут
    public static final double TARGET_RATING = 4.0;          // критерий 2: средняя оценка вопросов

    private final LessonRepository lessonRepository;
    private final QuestionRepository questionRepository;
    private final CheckRepository checkRepository;

    public MetricsService(LessonRepository lessonRepository, QuestionRepository questionRepository,
                          CheckRepository checkRepository) {
        this.lessonRepository = lessonRepository;
        this.questionRepository = questionRepository;
        this.checkRepository = checkRepository;
    }

    // Засекаем время: запоминаем текущий момент в наносекундах.
    public long startTimer() {
        return System.nanoTime();
    }

    // Сколько секунд прошло с момента start, с точностью до сотых.
    public double stopTimer(long start) {
        double seconds = (System.nanoTime() - start) / 1_000_000_000.0;
        return Math.round(seconds * 100) / 100.0;
    }

    // ---------- подсчёты через Stream API ----------

    public double averageGenerationSeconds(List<LessonPlan> plans) {
        return plans.stream()
                .mapToDouble(LessonPlan::getGenerationSeconds)
                .average()
                .orElse(0);
    }

    public double maxGenerationSeconds(List<LessonPlan> plans) {
        return plans.stream()
                .mapToDouble(LessonPlan::getGenerationSeconds)
                .max()
                .orElse(0);
    }

    // Сколько процентов планов сгенерировано быстрее, чем за 3 минуты.
    public double percentInTime(List<LessonPlan> plans) {
        if (plans.isEmpty()) {
            return 0;
        }
        long inTime = plans.stream()
                .filter(plan -> plan.getGenerationSeconds() <= MAX_GENERATION_SECONDS)
                .count();
        return inTime * 100.0 / plans.size();
    }

    public double averagePlanRating(List<LessonPlan> plans) {
        return plans.stream()
                .filter(LessonPlan::isRated)
                .mapToInt(LessonPlan::getRating)
                .average()
                .orElse(0);
    }

    // Средняя оценка вопросов. Вопросы без оценки (0) не учитываем.
    public double averageQuestionRating(List<Question> questions) {
        return questions.stream()
                .filter(Question::isRated)
                .mapToInt(Question::getRating)
                .average()
                .orElse(0);
    }

    public long countRated(List<Question> questions) {
        return questions.stream()
                .filter(Question::isRated)
                .count();
    }

    public double averageScorePercent(List<CheckResult> results) {
        return results.stream()
                .mapToDouble(CheckResult::getPercent)
                .average()
                .orElse(0);
    }

    // Сколько планов каждого типа: {"Семинар": 3, "Лабораторная работа": 1}.
    // Здесь обычный цикл и HashMap - так хорошо видно, как работает словарь.
    public Map<String, Integer> countPlansByType(List<LessonPlan> plans) {
        Map<String, Integer> counts = new HashMap<>();
        for (LessonPlan plan : plans) {
            String type = plan.getLesson().getType().getTitle();
            counts.put(type, counts.getOrDefault(type, 0) + 1);
        }
        return counts;
    }

    // Все показатели для вкладки «История и статистика» (и для REST API) одним словарём.
    public Map<String, Object> getSummary() {
        List<LessonPlan> plans = lessonRepository.findAllPlans();
        List<Question> questions = questionRepository.findAll();
        List<CheckResult> results = checkRepository.findAll();
        double maxSeconds = maxGenerationSeconds(plans);
        double questionRating = averageQuestionRating(questions);

        Map<String, Object> summary = new LinkedHashMap<>();   // LinkedHashMap сохраняет порядок ключей
        summary.put("planCount", plans.size());
        summary.put("avgSeconds", round(averageGenerationSeconds(plans)));
        summary.put("maxSeconds", round(maxSeconds));
        summary.put("percentInTime", round(percentInTime(plans)));
        summary.put("timeOk", !plans.isEmpty() && maxSeconds <= MAX_GENERATION_SECONDS);
        summary.put("avgPlanRating", round(averagePlanRating(plans)));
        summary.put("questionCount", questions.size());
        summary.put("ratedCount", countRated(questions));
        summary.put("avgQuestionRating", round(questionRating));
        summary.put("ratingOk", questionRating >= TARGET_RATING);
        summary.put("checkerTypes", AssignmentType.values().length);
        summary.put("checkedCount", results.size());
        summary.put("avgScorePercent", round(averageScorePercent(results)));
        summary.put("plansByType", countPlansByType(plans));
        return summary;
    }

    // Округление до десятых для показа в окне.
    private double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
