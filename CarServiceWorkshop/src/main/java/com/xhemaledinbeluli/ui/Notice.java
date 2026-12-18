package com.xhemaledinbeluli.ui;

import javafx.animation.PauseTransition;
import javafx.scene.control.Label;
import javafx.util.Duration;

/** The green message next to a screen's title, for example "Arben Gashi was saved." It hides after 5 seconds. */
class Notice extends Label {

    private final PauseTransition timer = new PauseTransition(Duration.seconds(5));

    Notice() {
        getStyleClass().add("notice");
        setVisible(false);
        timer.setOnFinished(event -> setVisible(false));
    }

    void show(String message) {
        setText(message);
        setVisible(true);
        timer.playFromStart();
    }
}
