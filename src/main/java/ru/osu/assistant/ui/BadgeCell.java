package ru.osu.assistant.ui;

import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

// Ячейка с цветной плашкой: «по ключу» - зелёная, «проверено ИИ» - фиолетовая
public class BadgeCell<S> extends TableCell<S, String> {

    @Override
    protected void updateItem(String item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setGraphic(null);
        } else {
            Label badge = new Label(item);
            badge.getStyleClass().add("badge");
            badge.getStyleClass().add(item.equals("по ключу") ? "badge-key" : "badge-ai");
            setGraphic(badge);
        }
    }
}
