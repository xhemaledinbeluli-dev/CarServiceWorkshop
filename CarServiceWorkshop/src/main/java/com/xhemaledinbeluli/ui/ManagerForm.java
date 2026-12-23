package com.xhemaledinbeluli.ui;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.function.Consumer;

/** What the forms for parts, services and employees have in common: a title, the fields, Save and Cancel. */
abstract class ManagerForm<R> extends VBox {

    private final Label title = new Label();
    private Consumer<String> onSaved; // receives the message for the user
    private Runnable onClose;

    /** Called by the form's constructor, after its fields exist. */
    protected void build(Node... fields) {
        title.getStyleClass().add("form-title");

        Button save = new Button("Save");
        save.getStyleClass().add("primary-button");
        save.setDefaultButton(true); // Enter saves
        save.setOnAction(event -> trySave());
        Button cancel = new Button("Cancel");
        cancel.setCancelButton(true); // Esc closes
        cancel.setOnAction(event -> onClose.run());
        HBox buttons = new HBox(save, cancel);
        buttons.getStyleClass().add("form-buttons");

        getStyleClass().addAll("card", "form");
        getChildren().add(title);
        getChildren().addAll(fields);
        getChildren().add(buttons);
    }

    void setActions(Consumer<String> onSaved, Runnable onClose) {
        this.onSaved = onSaved;
        this.onClose = onClose;
    }

    protected void setTitle(String text) {
        title.setText(text);
    }

    /** Fills the form with a row of the table, or empties it if the row is null (a new one). */
    abstract void open(R row);

    /** Saves the typed values and returns the message for the user. */
    protected abstract String save() throws SQLException;

    private void trySave() {
        try {
            onSaved.accept(save());
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e); // the form stays open, so nothing typed is lost
        }
    }
}
