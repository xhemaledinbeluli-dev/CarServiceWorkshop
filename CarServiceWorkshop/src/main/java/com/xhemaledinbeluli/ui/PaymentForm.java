package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.PaymentMethod;
import com.xhemaledinbeluli.model.ServiceOrderTotal;
import com.xhemaledinbeluli.service.PaymentService;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.function.Consumer;

/** The panel that takes a payment for a completed order (UC-03). */
class PaymentForm extends VBox {

    private final PaymentService service;
    private final Consumer<BigDecimal> onPaid; // receives the amount

    private final Label balance = new Label();
    private final Label paid = new Label();
    private final TextField amount = new TextField();
    private final ComboBox<PaymentMethod> method = new ComboBox<>();

    private int serviceOrderId;

    PaymentForm(PaymentService service, Consumer<BigDecimal> onPaid, Runnable onClose) {
        this.service = service;
        this.onPaid = onPaid;

        Label title = new Label("Take payment");
        title.getStyleClass().add("form-title");
        balance.getStyleClass().add("info-title");
        VBox info = new VBox(balance, paid);
        info.getStyleClass().add("info-box");

        method.getItems().setAll(PaymentMethod.values());
        method.setPromptText("Choose the method");
        method.setMaxWidth(Double.MAX_VALUE);
        Forms.showPromptWhenEmpty(method);
        Label hint = new Label("If the customer pays only a part, enter that amount.");
        hint.getStyleClass().add("field-hint");

        Button save = new Button("Save payment");
        save.getStyleClass().add("primary-button");
        save.setDefaultButton(true); // Enter saves
        save.setOnAction(event -> save());
        Button cancel = new Button("Cancel");
        cancel.setCancelButton(true); // Esc closes
        cancel.setOnAction(event -> onClose.run());
        HBox buttons = new HBox(save, cancel);
        buttons.getStyleClass().add("form-buttons");

        getStyleClass().addAll("card", "form");
        getChildren().addAll(title, info, Forms.field("Amount (€) *", amount, hint),
                Forms.field("Method *", method), buttons);
    }

    /** Suggests the whole open balance, because most customers pay everything at once. */
    void open(ServiceOrderTotal order) {
        serviceOrderId = order.serviceOrderId();
        balance.setText("To pay: " + Formats.money(order.balance()));
        paid.setText(Formats.money(order.paid()) + " of " + Formats.money(order.total()) + " is already paid.");
        amount.setText(order.balance().toPlainString());
        method.setValue(null);
        amount.requestFocus();
    }

    private void save() {
        try {
            BigDecimal value = Forms.decimal(amount.getText(), "Amount", 8, 2);
            service.record(serviceOrderId, value, method.getValue());
            onPaid.accept(value);
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e); // the form stays open, so nothing typed is lost
        }
    }
}
