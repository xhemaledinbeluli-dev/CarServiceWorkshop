package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.config.DbConnection;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.SQLException;

/** The main window. Each screen will be one tab. */
public class GarageFlowApp extends Application {

    @Override
    public void start(Stage stage) {
        if (!databaseIsReady()) {
            Platform.exit();
            return;
        }

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        stage.setTitle("GarageFlow");
        stage.setScene(new Scene(tabs, 1000, 600));
        stage.show();
    }

    /** Opens one connection at startup, so a wrong setting is noticed at once. */
    private boolean databaseIsReady() {
        try (Connection connection = DbConnection.getConnection()) {
            System.out.println("Connected to " + connection.getCatalog());
            return true;
        } catch (SQLException | IllegalStateException e) {
            Dialogs.error(e);
            return false;
        }
    }
}
