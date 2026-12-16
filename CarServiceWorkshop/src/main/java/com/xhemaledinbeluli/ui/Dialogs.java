package com.xhemaledinbeluli.ui;

import javafx.scene.control.Alert;

import java.sql.SQLException;

/** Message windows used by every screen (NFR-05). */
final class Dialogs {

    /** Our stored procedures use THROW with numbers from 50000 up. */
    private static final int FIRST_PROCEDURE_ERROR = 50000;

    private Dialogs() {
    }

    static void info(String message) {
        show(Alert.AlertType.INFORMATION, message);
    }

    static void error(Exception e) {
        e.printStackTrace(); // the technical details, for the developer
        show(Alert.AlertType.ERROR, messageFor(e));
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

    private static void show(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message);
        alert.setTitle("GarageFlow");
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
