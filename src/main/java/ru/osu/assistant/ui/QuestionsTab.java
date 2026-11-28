package ru.osu.assistant.ui;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.Tab;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;
import ru.osu.assistant.model.Lesson;
import ru.osu.assistant.model.Question;
import ru.osu.assistant.service.LessonPlanService;
import ru.osu.assistant.service.MetricsService;
import ru.osu.assistant.service.QuestionService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Вкладка «Вопросы к семинару»
@Component
public class QuestionsTab extends BaseTab {

    private final QuestionService questionService;
    private final LessonPlanService planService;
    private final MetricsService metrics;
    private final Map<Integer, Integer> ratings = new HashMap<>();   // id вопроса -> оценка (0 - нет оценки)

    @FXML
    private Tab tab;
    @FXML
    private ComboBox<Lesson> lessonBox;
    @FXML
    private Spinner<Integer> countSpinner;
    @FXML
    private Button generateButton;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private Label messageLabel;
    @FXML
    private Label listTitle;
    @FXML
    private VBox questionsBox;
    @FXML
    private Button saveButton;
    @FXML
    private Label averageLabel;

    public QuestionsTab(QuestionService questionService, LessonPlanService planService, MetricsService metrics) {
        this.questionService = questionService;
        this.planService = planService;
        this.metrics = metrics;
    }

    @FXML
    private void initialize() {
        countSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 15, 7));
        lessonBox.valueProperty().addListener((observable, oldLesson, newLesson) -> showQuestions());
        refreshOnOpen(tab);
        refresh();
    }

    @Override
    public void refresh() {
        Lesson selected = lessonBox.getValue();
        List<Lesson> lessons = planService.getAllLessons();
        lessonBox.getItems().setAll(lessons);
        if (selected != null) {
            selectLesson(selected.getId());
        } else if (!lessons.isEmpty()) {
            lessonBox.setValue(lessons.get(0));
        }
        showQuestions();
    }

    // вызывается кнопкой «Вопросы к этому занятию» на вкладке «План занятия»
    public void openLesson(Lesson lesson) {
        tab.getTabPane().getSelectionModel().select(tab);
        selectLesson(lesson.getId());
    }

    // занятия в списке заново прочитаны из базы, поэтому ищем по id
    private void selectLesson(int lessonId) {
        for (Lesson lesson : lessonBox.getItems()) {
            if (lesson.getId() == lessonId) {
                lessonBox.setValue(lesson);
            }
        }
    }

    @FXML
    private void onGenerate() {
        Lesson lesson = lessonBox.getValue();
        if (lesson == null) {
            showMessage(messageLabel, "Сначала создайте план занятия", true);
            return;
        }
        int count = countSpinner.getValue();
        // сохраняем уже выставленные оценки, иначе они пропадут при перерисовке списка
        questionService.saveRatings(collectRatings());

        Task<List<Question>> task = new Task<>() {
            @Override
            protected List<Question> call() throws Exception {
                return questionService.generateQuestions(lesson, count);
            }
        };
        task.setOnSucceeded(event -> {
            showQuestions();
            setBusy(false);
            showMessage(messageLabel, "Добавлено вопросов: " + task.getValue().size(), false);
        });
        task.setOnFailed(event -> {
            setBusy(false);
            showMessage(messageLabel, errorText(task.getException()), true);
        });
        setBusy(true);
        runInBackground(task);
    }

    @FXML
    private void onSaveRatings() {
        questionService.saveRatings(collectRatings());
        showQuestions();
        showMessage(messageLabel, "Оценки сохранены", false);
    }

    // только вопросы, которым уже поставили звёзды
    private Map<Integer, Integer> collectRatings() {
        Map<Integer, Integer> rated = new HashMap<>();
        for (Map.Entry<Integer, Integer> entry : ratings.entrySet()) {
            if (entry.getValue() > 0) {
                rated.put(entry.getKey(), entry.getValue());
            }
        }
        return rated;
    }

    private void showQuestions() {
        questionsBox.getChildren().clear();
        ratings.clear();
        Lesson lesson = lessonBox.getValue();
        if (lesson == null) {
            listTitle.setText("Вопросы");
            averageLabel.setText("");
            questionsBox.getChildren().add(emptyState("Занятий пока нет"));
            saveButton.setDisable(true);
            updateGenerateButton();
            return;
        }
        List<Question> questions = questionService.getQuestions(lesson.getId());
        listTitle.setText("Вопросы: " + lesson.getTopic());
        int number = 1;
        for (Question question : questions) {
            questionsBox.getChildren().add(makeRow(number, question));
            number++;
        }
        if (questions.isEmpty()) {
            questionsBox.getChildren().add(emptyState("Вопросов пока нет"));
        }
        saveButton.setDisable(questions.isEmpty());
        averageLabel.setText(String.format("Средняя оценка: %.1f из 5, оценено %d из %d",
                metrics.averageQuestionRating(questions), metrics.countRated(questions), questions.size()));
        updateGenerateButton();
    }

    // строка списка: номер, текст вопроса и пять звёзд
    private HBox makeRow(int number, Question question) {
        Label numberLabel = new Label(String.valueOf(number));
        numberLabel.getStyleClass().add("q-number");
        Label text = new Label(question.getText());
        text.setWrapText(true);
        text.setMinHeight(Region.USE_PREF_SIZE);
        text.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox row = new HBox(10, numberLabel, text);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("question-row");
        List<Button> stars = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            int rating = i;
            Button star = new Button("★");
            star.getStyleClass().add("star");
            star.setOnAction(event -> {
                ratings.put(question.getId(), rating);
                paintStars(stars, rating);
            });
            stars.add(star);
        }
        row.getChildren().addAll(stars);
        ratings.put(question.getId(), question.getRating());
        paintStars(stars, question.getRating());
        return row;
    }

    private void setBusy(boolean busy) {
        generateButton.setDisable(busy);
        lessonBox.setDisable(busy);
        progress.setVisible(busy);
        if (busy) {
            generateButton.setText("Нейросеть думает...");
            clearMessage(messageLabel);
        } else {
            updateGenerateButton();
        }
    }

    private void updateGenerateButton() {
        generateButton.setText(ratings.isEmpty() ? "Сгенерировать вопросы" : "Ещё вопросы");
    }
}
