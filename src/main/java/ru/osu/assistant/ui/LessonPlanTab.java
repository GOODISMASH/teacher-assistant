package ru.osu.assistant.ui;

import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Tab;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import org.springframework.stereotype.Component;
import ru.osu.assistant.model.Lesson;
import ru.osu.assistant.model.LessonPlan;
import ru.osu.assistant.model.LessonType;
import ru.osu.assistant.service.LessonPlanService;

import java.util.ArrayList;
import java.util.List;

// Вкладка «План занятия»
@Component
public class LessonPlanTab extends BaseTab {

    private final LessonPlanService planService;
    private final QuestionsTab questionsTab;
    private final List<Button> ratingButtons = new ArrayList<>();
    private LessonPlan currentPlan;   // план, открытый справа

    @FXML
    private Tab tab;
    @FXML
    private TextField disciplineField;
    @FXML
    private TextField topicField;
    @FXML
    private ComboBox<LessonType> typeBox;
    @FXML
    private TextField durationField;
    @FXML
    private ComboBox<Integer> courseBox;
    @FXML
    private Button generateButton;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private Label messageLabel;
    @FXML
    private ListView<LessonPlan> recentList;
    @FXML
    private Label planTitle;
    @FXML
    private FlowPane planMeta;
    @FXML
    private TextArea planText;
    @FXML
    private HBox ratingBox;
    @FXML
    private Label ratingLabel;
    @FXML
    private Button questionsButton;

    public LessonPlanTab(LessonPlanService planService, QuestionsTab questionsTab) {
        this.planService = planService;
        this.questionsTab = questionsTab;
    }

    @FXML
    private void initialize() {
        typeBox.getItems().addAll(LessonType.values());
        typeBox.setValue(LessonType.SEMINAR);
        courseBox.getItems().addAll(1, 2, 3, 4, 5, 6);
        courseBox.setValue(2);

        // пять звёзд для оценки плана
        for (int i = 1; i <= 5; i++) {
            int rating = i;
            Button star = new Button("★");
            star.getStyleClass().add("star");
            star.setOnAction(event -> ratePlan(rating));
            ratingButtons.add(star);
        }
        ratingBox.getChildren().addAll(ratingButtons);

        recentList.setPlaceholder(emptyState("Планов пока нет"));
        recentList.getSelectionModel().selectedItemProperty().addListener((observable, oldPlan, newPlan) -> {
            if (newPlan != null) {
                showPlan(newPlan);
            }
        });

        showPlan(null);
        refreshOnOpen(tab);
        refresh();
    }

    @Override
    public void refresh() {
        recentList.setItems(FXCollections.observableArrayList(planService.getRecentPlans(8)));
    }

    @FXML
    private void onGenerate() {
        Lesson lesson = readLesson();
        if (lesson == null) {
            return;
        }
        Task<LessonPlan> task = new Task<>() {
            @Override
            protected LessonPlan call() throws Exception {
                return planService.generatePlan(lesson);
            }
        };
        task.setOnSucceeded(event -> {
            setBusy(false);
            showPlan(task.getValue());
            refresh();
            showMessage(messageLabel, "План сохранён", false);
        });
        task.setOnFailed(event -> {
            setBusy(false);
            showMessage(messageLabel, errorText(task.getException()), true);
        });
        setBusy(true);
        runInBackground(task);
    }

    // значения проверяют сеттеры класса Lesson
    private Lesson readLesson() {
        try {
            int duration = Integer.parseInt(durationField.getText().trim());
            return new Lesson(disciplineField.getText(), topicField.getText(), typeBox.getValue(),
                    duration, courseBox.getValue());
        } catch (NumberFormatException e) {
            showMessage(messageLabel, "Длительность должна быть целым числом", true);
        } catch (IllegalArgumentException e) {
            showMessage(messageLabel, e.getMessage(), true);
        }
        return null;
    }

    private void setBusy(boolean busy) {
        generateButton.setDisable(busy);
        generateButton.setText(busy ? "Нейросеть думает..." : "Сгенерировать");
        progress.setVisible(busy);
        if (busy) {
            clearMessage(messageLabel);
        }
    }

    private void showPlan(LessonPlan plan) {
        currentPlan = plan;
        ratingBox.setDisable(plan == null);
        questionsButton.setDisable(plan == null);
        ratingLabel.setText("");
        planMeta.getChildren().clear();
        if (plan == null) {
            planTitle.setText("План не выбран");
            planText.setText("");
            paintStars(ratingButtons, 0);
            return;
        }
        Lesson lesson = plan.getLesson();
        planTitle.setText(lesson.getTopic());
        planMeta.getChildren().addAll(chip(lesson.getDiscipline()), chip(lesson.getType().getTitle()),
                chip(lesson.getDurationMinutes() + " мин"), chip(lesson.getCourse() + " курс"),
                chip(String.format("%.2f", plan.getGenerationSeconds()) + " с"));
        planText.setText(plan.getText());
        paintStars(ratingButtons, plan.getRating());
        if (plan.isRated()) {
            ratingLabel.setText("оценка сохранена");
        }
    }

    private Label chip(String text) {
        Label chip = new Label(text);
        chip.getStyleClass().add("meta-chip");
        return chip;
    }

    private void ratePlan(int rating) {
        planService.ratePlan(currentPlan.getId(), rating);
        currentPlan.setRating(rating);
        paintStars(ratingButtons, rating);
        ratingLabel.setText("оценка сохранена");
    }

    @FXML
    private void onOpenQuestions() {
        questionsTab.openLesson(currentPlan.getLesson());
    }

    // вызывается из вкладки «История» по двойному щелчку
    public void openPlan(LessonPlan plan) {
        tab.getTabPane().getSelectionModel().select(tab);
        showPlan(plan);
    }
}
