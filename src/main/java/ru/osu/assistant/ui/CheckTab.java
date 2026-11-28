package ru.osu.assistant.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.springframework.stereotype.Component;
import ru.osu.assistant.model.Assignment;
import ru.osu.assistant.model.AssignmentType;
import ru.osu.assistant.model.CheckResult;
import ru.osu.assistant.service.CheckService;
import ru.osu.assistant.service.MetricsService;

import java.util.List;

// Вкладка «Проверка работ»
@Component
public class CheckTab extends BaseTab {

    private final CheckService checkService;
    private final MetricsService metrics;

    @FXML
    private ComboBox<AssignmentType> typeBox;
    @FXML
    private TextField titleField;
    @FXML
    private TextField maxScoreField;
    @FXML
    private TextArea taskArea;
    @FXML
    private TextArea referenceArea;
    @FXML
    private TextArea answersArea;
    @FXML
    private Button checkButton;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private Label messageLabel;
    @FXML
    private Label summaryLabel;
    @FXML
    private TableView<CheckResult> resultsTable;
    @FXML
    private TableColumn<CheckResult, String> codeColumn;
    @FXML
    private TableColumn<CheckResult, String> scoreColumn;
    @FXML
    private TableColumn<CheckResult, String> commentColumn;
    @FXML
    private TableColumn<CheckResult, String> methodColumn;

    public CheckTab(CheckService checkService, MetricsService metrics) {
        this.checkService = checkService;
        this.metrics = metrics;
    }

    @FXML
    private void initialize() {
        typeBox.getItems().addAll(AssignmentType.values());
        typeBox.setValue(AssignmentType.TEST);

        // что показывать в каждой колонке
        codeColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getSubmission().getWorkCode()));
        scoreColumn.setCellValueFactory(row -> new SimpleStringProperty(
                format(row.getValue().getScore()) + " из " + format(row.getValue().getMaxScore())));
        commentColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getComment()));
        commentColumn.setCellFactory(column -> new WrapTextCell<>());
        methodColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().isCheckedByAi() ? "проверено ИИ" : "по ключу"));
        methodColumn.setCellFactory(column -> new BadgeCell<>());
        resultsTable.setPlaceholder(emptyState("Результатов пока нет"));
    }

    // на этой вкладке из базы ничего не читаем
    @Override
    public void refresh() {
    }

    @FXML
    private void onCheck() {
        Assignment assignment;
        List<String> answers;
        try {
            double maxScore = Double.parseDouble(maxScoreField.getText().trim().replace(',', '.'));
            assignment = new Assignment(titleField.getText(), typeBox.getValue(), taskArea.getText(),
                    referenceArea.getText(), maxScore);
            answers = checkService.splitAnswers(answersArea.getText());
        } catch (NumberFormatException e) {
            // NumberFormatException - наследник IllegalArgumentException, поэтому этот catch первый
            showMessage(messageLabel, "Максимальный балл нужно указать числом", true);
            return;
        } catch (IllegalArgumentException e) {
            showMessage(messageLabel, e.getMessage(), true);
            return;
        }

        Task<List<CheckResult>> task = new Task<>() {
            @Override
            protected List<CheckResult> call() throws Exception {
                return checkService.checkAll(assignment, answers);
            }
        };
        task.setOnSucceeded(event -> {
            setBusy(false);
            List<CheckResult> results = task.getValue();
            resultsTable.getItems().setAll(results);
            summaryLabel.setText(String.format("Проверено работ: %d, средний результат: %.1f%%",
                    results.size(), metrics.averageScorePercent(results)));
            showMessage(messageLabel, "Готово", false);
        });
        task.setOnFailed(event -> {
            setBusy(false);
            showMessage(messageLabel, errorText(task.getException()), true);
        });
        setBusy(true);
        runInBackground(task);
    }

    private void setBusy(boolean busy) {
        checkButton.setDisable(busy);
        checkButton.setText(busy ? "Проверяем..." : "Проверить работы");
        progress.setVisible(busy);
        if (busy) {
            clearMessage(messageLabel);
        }
    }

    // 8.0 -> «8», 7.5 -> «7,5»
    private String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }
        return String.format("%.1f", value);
    }

    @FXML
    private void onExampleTest() {
        fillExample(AssignmentType.TEST);
    }

    @FXML
    private void onExampleEssay() {
        fillExample(AssignmentType.ESSAY);
    }

    @FXML
    private void onExampleProblem() {
        fillExample(AssignmentType.PROBLEM);
    }

    // готовые примеры для демонстрации
    private void fillExample(AssignmentType type) {
        typeBox.setValue(type);
        maxScoreField.setText("10");
        switch (type) {
            case TEST:
                titleField.setText("Тест по теме «Наследование»");
                taskArea.setText("5 вопросов, в каждом один правильный ответ");
                referenceArea.setText("1-А; 2-В; 3-Б; 4-Г; 5-А");
                answersArea.setText("""
                        1-А; 2-В; 3-Б; 4-Г; 5-А
                        ---
                        1-А; 2-Б; 3-Б; 4-Г; 5-В
                        ---
                        1-В; 2-В; 3-А""");
                break;
            case ESSAY:
                titleField.setText("Эссе «Зачем нужна инкапсуляция»");
                taskArea.setText("Роль инкапсуляции в объектно-ориентированном программировании");
                referenceArea.setText("раскрытие темы - 4 балла, аргументация - 3, грамотность - 3");
                answersArea.setText("""
                        Инкапсуляция - один из главных принципов ООП. Она означает, что данные объекта
                        спрятаны внутри класса, а работать с ними можно только через открытые методы.
                        Например, у класса банковского счёта поле баланса закрыто, и изменить его можно
                        только методами пополнения и снятия, которые проверяют сумму. Благодаря этому
                        объект не может оказаться в неправильном состоянии: баланс не станет отрицательным
                        из-за случайной ошибки в другой части программы. Второе преимущество - можно менять
                        внутреннее устройство класса, не трогая код, который им пользуется. Если завтра
                        баланс будет храниться в копейках, а не в рублях, остальная программа этого не
                        заметит. В больших проектах это особенно важно: десятки разработчиков работают
                        с одними и теми же классами, и без инкапсуляции любое изменение ломало бы чужой код.
                        Поэтому я считаю, что инкапсуляция делает программы надёжнее и проще в развитии.
                        ---
                        Инкапсуляция нужна, чтобы скрывать поля класса. Поля делают private, а для доступа
                        пишут геттеры и сеттеры. Так другие классы не могут случайно испортить данные.
                        Это удобно и безопасно, поэтому инкапсуляцию используют почти во всех программах.
                        ---
                        Инкапсуляция это когда поля private.""");
                break;
            case PROBLEM:
                titleField.setText("Задача на производную");
                taskArea.setText("Найдите значение производной функции f(x) = x^2 + 3x в точке x = 2.");
                referenceArea.setText("7");
                answersArea.setText("""
                        f'(x) = 2x + 3
                        f'(2) = 2 * 2 + 3 = 7
                        Ответ: 7
                        ---
                        f'(x) = 2x + 3x = 5x
                        f'(2) = 5 * 2 = 10
                        Ответ: 10
                        ---
                        Производная равна 2x + 3, значит f'(2) = 7""");
                break;
            default:
                break;
        }
        clearMessage(messageLabel);
    }
}
