package ru.osu.assistant.ui;

import javafx.application.HostServices;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.osu.assistant.model.LessonPlan;
import ru.osu.assistant.service.LessonPlanService;
import ru.osu.assistant.service.MetricsService;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Вкладка «История и статистика»
@Component
public class HistoryTab extends BaseTab {

    private static final String ALL_DISCIPLINES = "Все дисциплины";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final LessonPlanService planService;
    private final MetricsService metrics;
    private final LessonPlanTab planTab;
    private final int port;               // порт REST-сервиса
    private HostServices hostServices;    // нужен, чтобы открыть ссылку в браузере

    @FXML
    private Tab tab;
    @FXML
    private Label timeValue;
    @FXML
    private Label timeNote;
    @FXML
    private Label timeBadge;
    @FXML
    private Label ratingValue;
    @FXML
    private Label ratingNote;
    @FXML
    private Label ratingBadge;
    @FXML
    private Label checkValue;
    @FXML
    private Label checkNote;
    @FXML
    private Label checkBadge;
    @FXML
    private ComboBox<String> disciplineBox;
    @FXML
    private TableView<LessonPlan> plansTable;
    @FXML
    private TableColumn<LessonPlan, String> dateColumn;
    @FXML
    private TableColumn<LessonPlan, String> disciplineColumn;
    @FXML
    private TableColumn<LessonPlan, String> topicColumn;
    @FXML
    private TableColumn<LessonPlan, String> typeColumn;
    @FXML
    private TableColumn<LessonPlan, String> secondsColumn;
    @FXML
    private TableColumn<LessonPlan, String> ratingColumn;
    @FXML
    private Label byTypeLabel;
    @FXML
    private Hyperlink restLink;

    public HistoryTab(LessonPlanService planService, MetricsService metrics, LessonPlanTab planTab,
                      @Value("${server.port:8080}") int port) {
        this.planService = planService;
        this.metrics = metrics;
        this.planTab = planTab;
        this.port = port;
    }

    public void setHostServices(HostServices hostServices) {
        this.hostServices = hostServices;
    }

    @FXML
    private void initialize() {
        dateColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getCreatedAt().format(DATE_FORMAT)));
        disciplineColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getLesson().getDiscipline()));
        disciplineColumn.setCellFactory(column -> new WrapTextCell<>());
        topicColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getLesson().getTopic()));
        topicColumn.setCellFactory(column -> new WrapTextCell<>());
        typeColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getLesson().getType().getTitle()));
        secondsColumn.setCellValueFactory(row -> new SimpleStringProperty(
                String.format("%.2f", row.getValue().getGenerationSeconds())));
        ratingColumn.setCellValueFactory(row -> new SimpleStringProperty(stars(row.getValue().getRating())));
        plansTable.setPlaceholder(emptyState("Планов пока нет"));

        // двойной щелчок открывает план на первой вкладке
        plansTable.setOnMouseClicked(event -> {
            LessonPlan plan = plansTable.getSelectionModel().getSelectedItem();
            if (event.getClickCount() == 2 && plan != null) {
                planTab.openPlan(plan);
            }
        });
        disciplineBox.setOnAction(event -> showPlans());
        restLink.setText("http://localhost:" + port + "/api/stats");

        refreshOnOpen(tab);
        refresh();
    }

    @Override
    public void refresh() {
        String selected = disciplineBox.getValue();
        disciplineBox.getItems().setAll(ALL_DISCIPLINES);
        disciplineBox.getItems().addAll(planService.getDisciplines());
        if (selected == null || !disciplineBox.getItems().contains(selected)) {
            selected = ALL_DISCIPLINES;
        }
        disciplineBox.setValue(selected);
        showStats();
        showPlans();
    }

    private void showStats() {
        Map<String, Object> stats = metrics.getSummary();

        timeValue.setText(String.format("%.1f с", stats.get("avgSeconds")));
        timeNote.setText(String.format("в среднем; максимум %.1f с, цель — до %d с",
                stats.get("maxSeconds"), MetricsService.MAX_GENERATION_SECONDS));
        String timeWait = (Integer) stats.get("planCount") == 0 ? "нет данных" : "дольше цели";
        showBadge(timeBadge, (Boolean) stats.get("timeOk"), timeWait);

        ratingValue.setText(String.format("%.1f из 5", stats.get("avgQuestionRating")));
        ratingNote.setText(String.format("оценено %s из %s, цель — от %.1f",
                stats.get("ratedCount"), stats.get("questionCount"), MetricsService.TARGET_RATING));
        String ratingWait = (Long) stats.get("ratedCount") == 0 ? "нет оценок" : "пока ниже цели";
        showBadge(ratingBadge, (Boolean) stats.get("ratingOk"), ratingWait);

        checkValue.setText(stats.get("checkerTypes") + " типа заданий");
        checkNote.setText(String.format("проверено работ: %s, средний результат %.1f%%",
                stats.get("checkedCount"), stats.get("avgScorePercent")));
        showBadge(checkBadge, (Integer) stats.get("checkerTypes") >= 3, "меньше трёх типов");
    }

    private void showBadge(Label badge, boolean ok, String waitText) {
        badge.setText(ok ? "критерий выполнен" : waitText);
        badge.getStyleClass().removeAll("badge-ok", "badge-wait");
        badge.getStyleClass().add(ok ? "badge-ok" : "badge-wait");
    }

    private void showPlans() {
        String discipline = disciplineBox.getValue();
        if (ALL_DISCIPLINES.equals(discipline)) {
            discipline = null;   // null значит «без фильтра»
        }
        List<LessonPlan> plans = planService.getPlans(discipline);
        plansTable.getItems().setAll(plans);

        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : metrics.countPlansByType(plans).entrySet()) {
            parts.add(entry.getKey() + " — " + entry.getValue());
        }
        byTypeLabel.setText(parts.isEmpty() ? "" : "По типам занятий: " + String.join("; ", parts));
    }

    // 4 -> «★★★★☆», без оценки - тире
    private String stars(int rating) {
        if (rating == 0) {
            return "—";
        }
        return "★".repeat(rating) + "☆".repeat(5 - rating);
    }

    @FXML
    private void onOpenRest() {
        if (hostServices != null) {
            hostServices.showDocument(restLink.getText());
        }
    }
}
