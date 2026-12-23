package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.Employee;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** The main layout: the menu with the logged-in user on the left, and the open screen in the middle. */
class MainView extends BorderPane {

    private final VBox menu = new VBox();
    private final VBox screens = new VBox(); // the menu buttons
    private final ToggleGroup menuButtons = new ToggleGroup();

    MainView(Employee user, Runnable onLogOut) {
        Label name = new Label("GarageFlow");
        name.getStyleClass().add("app-name");
        Label subtitle = new Label("Car Service Workshop");
        subtitle.getStyleClass().add("app-subtitle");

        Label userName = new Label(user.toString());
        userName.getStyleClass().add("user-name");
        Label role = new Label(user.role().toString());
        role.getStyleClass().add("user-role");
        Button logOut = new Button("Log out");
        logOut.getStyleClass().add("log-out-button");
        logOut.setMaxWidth(Double.MAX_VALUE);
        logOut.setOnAction(event -> onLogOut.run());

        screens.getStyleClass().add("menu-screens");
        VBox.setVgrow(screens, Priority.ALWAYS); // pushes the user to the bottom
        menu.getStyleClass().add("menu");
        menu.getChildren().addAll(name, subtitle, screens, userName, role, logOut);
        setLeft(menu);
    }

    /** Adds a screen to the menu. onOpen loads its data each time the user opens it. */
    void addScreen(String title, String iconStyle, Node screen, Runnable onOpen) {
        Region icon = new Region();
        icon.getStyleClass().addAll("menu-icon", iconStyle);

        ToggleButton button = new ToggleButton(title, icon);
        button.getStyleClass().add("menu-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setToggleGroup(menuButtons);
        button.setOnAction(event -> {
            button.setSelected(true); // a second click must not switch the button off
            setCenter(screen);
            onOpen.run();
        });
        screens.getChildren().add(button);
    }

    /** Shows a screen that has no menu button of its own, for example the details of one order. */
    void showInside(Node screen) {
        setCenter(screen);
    }

    void openFirstScreen() {
        ((ToggleButton) menuButtons.getToggles().getFirst()).fire();
    }
}
