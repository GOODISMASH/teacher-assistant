package ru.osu.assistant.ui;

import javafx.scene.control.TableCell;
import javafx.scene.text.Text;

// Ячейка таблицы с переносом длинного текста
public class WrapTextCell<S> extends TableCell<S, String> {

    @Override
    protected void updateItem(String item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setGraphic(null);
        } else {
            Text text = new Text(item);
            text.getStyleClass().add("wrap-text");
            text.wrappingWidthProperty().bind(getTableColumn().widthProperty().subtract(16));
            setGraphic(text);
        }
    }
}
