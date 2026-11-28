package ru.osu.assistant.rest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.osu.assistant.model.LessonPlan;
import ru.osu.assistant.service.LessonPlanService;
import ru.osu.assistant.service.MetricsService;

import java.util.List;
import java.util.Map;

// REST-сервис Spring Boot: те же показатели и планы, что на вкладке «История и статистика»,
// но в формате JSON - для других программ. Работает, пока открыто окно ассистента.
// Например, http://localhost:8080/api/stats
@RestController
@RequestMapping("/api")
public class ApiController {

    private final LessonPlanService planService;
    private final MetricsService metrics;

    public ApiController(LessonPlanService planService, MetricsService metrics) {
        this.planService = planService;
        this.metrics = metrics;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return metrics.getSummary();
    }

    @GetMapping("/plans")
    public List<LessonPlan> plans() {
        return planService.getPlans(null);
    }

    @GetMapping("/plans/{id}")
    public ResponseEntity<LessonPlan> plan(@PathVariable("id") int id) {
        LessonPlan plan = planService.getPlan(id);
        if (plan == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(plan);
    }
}
