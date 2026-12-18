package com.xhemaledinbeluli.ui;

import javafx.scene.control.Label;

/** A status as a small coloured label. "In progress" gets the style class "status-in-progress". */
class StatusLabel extends Label {

    StatusLabel(String status) {
        show(status);
    }

    void show(String status) {
        setText(status);
        getStyleClass().setAll("label", "status", "status-" + status.toLowerCase().replace(' ', '-'));
    }
}
