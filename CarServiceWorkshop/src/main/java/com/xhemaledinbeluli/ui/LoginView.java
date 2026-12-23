package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.service.LoginService;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;

/** The first screen: an employee logs in with an email and a password (NFR-03). */
class LoginView extends StackPane {

    private final LoginService service;
    private final Runnable onLoggedIn;

    private final TextField email = new TextField();
    private final PasswordField password = new PasswordField();

    LoginView(LoginService service, Runnable onLoggedIn) {
        this.service = service;
        this.onLoggedIn = onLoggedIn;

        Label name = new Label("GarageFlow");
        name.getStyleClass().add("login-title");
        Label subtitle = new Label("Car Service Workshop");
        subtitle.getStyleClass().add("field-label");
        VBox title = new VBox(name, subtitle);

        Button logIn = new Button("Log in");
        logIn.getStyleClass().add("primary-button");
        logIn.setMaxWidth(Double.MAX_VALUE);
        logIn.setDefaultButton(true); // Enter logs in
        logIn.setOnAction(event -> logIn());

        VBox card = new VBox(title, Forms.field("Email", email), Forms.field("Password", password), logIn);
        card.getStyleClass().addAll("card", "form", "login-card");
        card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE); // stays small in the middle of the window
        getChildren().add(card);
        Platform.runLater(email::requestFocus); // only works after the screen is in the window
    }

    private void logIn() {
        try {
            service.logIn(email.getText(), password.getText());
            onLoggedIn.run();
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
            password.clear();
            (email.getText().isBlank() ? email : password).requestFocus();
        }
    }
}
