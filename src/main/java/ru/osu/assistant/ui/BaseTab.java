package ru.osu.assistant.ui;

import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

// Общий родитель вкладок
public abstract class BaseTab {

    // что перечитать из базы, когда открыли вкладку
    public abstract void refresh();

    protected void refreshOnOpen(Tab tab) {
        tab.setOnSelectionChanged(event -> {
            if (tab.isSelected()) {
                refresh();
            }
        });
    }

    // запросы к нейросети идут в отдельном потоке, иначе окно зависнет
    protected void runInBackground(Task<?> task) {
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    protected void showMessage(Label label, String text, boolean error) {
        label.setText(text);
        label.getStyleClass().removeAll("message-ok", "message-error");
        label.getStyleClass().add(error ? "message-error" : "message-ok");
    }

    protected void clearMessage(Label label) {
        label.setText("");
        label.getStyleClass().removeAll("message-ok", "message-error");
    }

    protected String errorText(Throwable error) {
        if (error.getMessage() == null) {
            return "Ошибка: " + error.getClass().getSimpleName();
        }
        return error.getMessage();
    }

    // закрашиваем первые rating звёзд
    protected void paintStars(List<Button> stars, int rating) {
        for (int i = 0; i < stars.size(); i++) {
            stars.get(i).getStyleClass().remove("on");
            if (i < rating) {
                stars.get(i).getStyleClass().add("on");
            }
        }
    }

    // заглушка для пустого списка или таблицы
    protected VBox emptyState(String text) {
        Region icon = new Region();
        icon.getStyleClass().addAll("empty-icon", "icon-inbox");
        Label label = new Label(text);
        label.getStyleClass().add("empty-text");
        VBox box = new VBox(8, icon, label);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("empty-state");
        return box;
    }
}
