package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.Employee;
import com.xhemaledinbeluli.model.Role;
import com.xhemaledinbeluli.model.ServiceType;
import com.xhemaledinbeluli.service.CurrentUser;
import com.xhemaledinbeluli.service.ServiceOrderService;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.function.Consumer;

/** The panel that adds work to an order (FR-05). It stays open, so several services can be added. */
class AddWorkForm extends VBox {

    private final ServiceOrderService service;
    private final Consumer<String> onAdded; // receives the message for the user

    private final ComboBox<ServiceType> type = new ComboBox<>();
    private final ComboBox<Employee> mechanic = new ComboBox<>();
    private final TextField hours = new TextField();
    private final TextField price = new TextField();

    private int serviceOrderId;

    AddWorkForm(ServiceOrderService service, Consumer<String> onAdded, Runnable onClose) {
        this.service = service;
        this.onAdded = onAdded;

        Label title = new Label("Add work");
        title.getStyleClass().add("form-title");

        type.setPromptText("Choose the service");
        type.setMaxWidth(Double.MAX_VALUE);
        Forms.showPromptWhenEmpty(type);
        type.valueProperty().addListener((value, before, chosen) -> showCatalogueValues(chosen));
        mechanic.setPromptText("Choose the mechanic");
        mechanic.setMaxWidth(Double.MAX_VALUE);
        Forms.showPromptWhenEmpty(mechanic);
        Label priceHint = new Label("Leave the price empty to use the catalogue price.");
        priceHint.getStyleClass().add("field-hint");

        Button add = new Button("Add work");
        add.getStyleClass().add("primary-button");
        add.setDefaultButton(true); // Enter adds
        add.setOnAction(event -> add());
        Button close = new Button("Close");
        close.setCancelButton(true); // Esc closes
        close.setOnAction(event -> onClose.run());
        HBox buttons = new HBox(add, close);
        buttons.getStyleClass().add("form-buttons");

        getStyleClass().addAll("card", "form");
        getChildren().addAll(
                title,
                Forms.field("Service *", type),
                Forms.field("Mechanic *", mechanic),
                Forms.row(Forms.field("Hours *", hours), Forms.field("Price (€)", price)),
                priceHint,
                buttons);
    }

    void open(int serviceOrderId) throws SQLException {
        this.serviceOrderId = serviceOrderId;
        type.getItems().setAll(service.findServiceTypes());
        mechanic.getItems().setAll(service.findMechanics());
        Employee user = CurrentUser.get();
        mechanic.setValue(user.role() == Role.MECHANIC ? user : null); // mostly the mechanic's own work
        clear();
    }

    /** The mechanic stays chosen, because the same person often does the next job too. */
    private void clear() {
        type.setValue(null);
        type.requestFocus();
    }

    /** Suggests the usual hours, and shows the catalogue price as a grey hint. */
    private void showCatalogueValues(ServiceType chosen) {
        hours.setText(chosen == null ? "" : chosen.standardHours().toPlainString());
        price.clear();
        price.setPromptText(chosen == null ? "" : chosen.standardPrice().toPlainString());
    }

    private void add() {
        try {
            ServiceType chosen = type.getValue();
            service.addService(
                    serviceOrderId,
                    chosen,
                    mechanic.getValue(),
                    Forms.decimal(hours.getText(), "Hours", 3, 1),
                    Forms.decimal(price.getText(), "Price", 8, 2));
            clear();
            onAdded.accept("\"" + chosen.name() + "\" was added.");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e); // nothing typed is lost
        }
    }
}
