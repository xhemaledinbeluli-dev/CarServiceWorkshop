package com.xhemaledinbeluli.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Region;
import javafx.stage.Window;

import java.sql.SQLException;

/** Message windows used by every screen (NFR-05). */
final class Dialogs {

    /** Our stored procedures use THROW with numbers from 50000 up. */
    private static final int FIRST_PROCEDURE_ERROR = 50000;

    private Dialogs() {
    }

    static void info(String message) {
        create(Alert.AlertType.INFORMATION, message, ButtonType.OK).showAndWait();
    }

    static void error(Exception e) {
        e.printStackTrace(); // the technical details, for the developer
        create(Alert.AlertType.ERROR, messageFor(e), ButtonType.OK).showAndWait();
    }

    /** Asks before something important. Returns true only if the user clicks the yes button. */
    static boolean confirm(String question, String yesText) {
        ButtonType yes = new ButtonType(yesText, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = create(Alert.AlertType.CONFIRMATION, question, yes, cancel);
        return alert.showAndWait().orElse(cancel) == yes;
    }

    /** Chooses what the user reads. */
    private static String messageFor(Exception e) {
        if (e instanceof SQLException sqlError) {
            if (sqlError.getErrorCode() >= FIRST_PROCEDURE_ERROR) {
                return e.getMessage(); // written for the user in 03_logic.sql
            }
            return "The database did not answer correctly. "
                    + "Check that SQL Server is running and that db.properties is correct.";
        }
        if (e instanceof IllegalArgumentException || e instanceof IllegalStateException) {
            return e.getMessage(); // written for the user in our own Java code
        }
        return "Something unexpected went wrong. Please try again.";
    }

    private static Alert create(Alert.AlertType type, String message, ButtonType... buttons) {
        Alert alert = new Alert(type, message, buttons);
        alert.setTitle("GarageFlow");
        alert.setHeaderText(null);
        alert.getDialogPane().getStylesheets().add(GarageFlowApp.STYLESHEET);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE); // long messages are not cut off
        // keeps the message in front of the main window, if it is already open
        Window.getWindows().stream().findFirst().ifPresent(alert::initOwner);
        return alert;
    }
}
