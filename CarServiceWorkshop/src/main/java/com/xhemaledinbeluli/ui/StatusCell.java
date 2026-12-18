package com.xhemaledinbeluli.ui;

import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

/** Shows a status as a small coloured label. "In progress" gets the style class "status-in-progress". */
class StatusCell<R> extends TableCell<R, String> {

    @Override
    protected void updateItem(String status, boolean empty) {
        super.updateItem(status, empty);
        if (empty || status == null) {
            setGraphic(null);
            return;
        }
        Label label = new Label(status);
        label.getStyleClass().addAll("status", "status-" + status.toLowerCase().replace(' ', '-'));
        setGraphic(label);
    }
}
