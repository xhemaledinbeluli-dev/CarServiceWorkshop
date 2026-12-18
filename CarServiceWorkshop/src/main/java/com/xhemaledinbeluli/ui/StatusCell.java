package com.xhemaledinbeluli.ui;

import javafx.scene.control.TableCell;

/** Shows a status label inside a table. */
class StatusCell<R> extends TableCell<R, String> {

    @Override
    protected void updateItem(String status, boolean empty) {
        super.updateItem(status, empty);
        setGraphic(empty || status == null ? null : new StatusLabel(status));
    }
}
