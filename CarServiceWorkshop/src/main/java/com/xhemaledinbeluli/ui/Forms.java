package com.xhemaledinbeluli.ui;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;

/** Helpers that every form uses. */
final class Forms {

    private Forms() {
    }

    /** An input with its label above it. The other nodes go below the input. */
    static VBox field(String text, Node input, Node... below) {
        Label label = new Label(text);
        label.setLabelFor(input);
        label.getStyleClass().add("field-label");
        VBox box = new VBox(label, input);
        box.getChildren().addAll(below);
        box.getStyleClass().add("field");
        return box;
    }

    /** Two fields side by side, each taking half of the width. */
    static HBox row(VBox left, VBox right) {
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        left.setPrefWidth(0);
        right.setPrefWidth(0);
        HBox row = new HBox(left, right);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().add("field-row");
        return row;
    }

    static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible); // a hidden node takes no space
    }

    /**
     * Reads a whole number. Spaces, dots and commas are allowed, so "125 000" works.
     * An empty field gives -1, so the service reports it in the same order as the other fields.
     */
    static int number(String text, String fieldName) {
        String digits = text == null ? "" : text.replaceAll("[\\s.,]", "");
        if (digits.isEmpty()) {
            return -1;
        }
        if (!digits.matches("\\d{1,9}")) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
        return Integer.parseInt(digits);
    }

    /**
     * Reads a number with decimals. Both "45.50" and "45,50" work. An empty field gives null.
     * The number must fit the column, for example 8 and 2 digits for DECIMAL(10,2),
     * so the database never rounds it without telling the user.
     */
    static BigDecimal decimal(String text, String fieldName, int wholeDigits, int decimals) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String number = text.strip().replace(',', '.');
        if (!number.matches("\\d{1," + wholeDigits + "}(\\.\\d{1," + decimals + "})?")) {
            String example = decimals == 1 ? "1.5" : "45.50";
            throw new IllegalArgumentException(fieldName + " must be a number like " + example + ".");
        }
        return new BigDecimal(number);
    }

    /**
     * JavaFX hides a ComboBox's prompt text after its value was set back to null.
     * This cell shows the prompt again whenever nothing is chosen.
     */
    static <T> void showPromptWhenEmpty(ComboBox<T> box) {
        box.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                boolean nothingChosen = empty || item == null;
                if (nothingChosen) {
                    setText(box.getPromptText());
                } else {
                    setText(box.getConverter() == null ? item.toString() : box.getConverter().toString(item));
                }
                pseudoClassStateChanged(PseudoClass.getPseudoClass("prompt"), nothingChosen);
            }
        });
    }
}
