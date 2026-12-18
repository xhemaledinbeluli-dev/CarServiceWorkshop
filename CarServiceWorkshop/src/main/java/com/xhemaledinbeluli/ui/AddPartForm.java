package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.Part;
import com.xhemaledinbeluli.service.ServiceOrderService;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.function.Consumer;

/** The panel that records a part used on an order (UC-02). It stays open, so several parts can be added. */
class AddPartForm extends VBox {

    private final ServiceOrderService service;
    private final Consumer<String> onAdded; // receives the message for the user

    private final TextField partNumber = new TextField();
    private final Label name = new Label();
    private final Label price = new Label();
    private final Label stock = new Label();
    private final TextField quantity = new TextField();
    private final Button add = new Button("Add part");
    private final VBox details; // hidden until a part is found

    private int serviceOrderId;
    private Part part;

    AddPartForm(ServiceOrderService service, Consumer<String> onAdded, Runnable onClose) {
        this.service = service;
        this.onAdded = onAdded;

        Label title = new Label("Add part");
        title.getStyleClass().add("form-title");

        partNumber.setPromptText("OF-1001");
        partNumber.setOnAction(event -> findPart()); // Enter searches
        // another number means another part, so the old details must not stay on the screen
        partNumber.textProperty().addListener((text, before, after) -> clearPart());
        Button find = new Button("Find");
        find.setOnAction(event -> findPart());
        HBox.setHgrow(partNumber, Priority.ALWAYS);
        HBox numberRow = new HBox(partNumber, find);
        numberRow.getStyleClass().add("field-row");

        name.getStyleClass().add("info-title");
        name.setWrapText(true);
        VBox info = new VBox(name, price, stock);
        info.getStyleClass().add("info-box");
        details = new VBox(info, Forms.field("Quantity *", quantity));
        details.getStyleClass().add("form-fields");

        add.getStyleClass().add("primary-button");
        add.setDefaultButton(true); // Enter adds
        add.setOnAction(event -> add());
        Button close = new Button("Close");
        close.setCancelButton(true); // Esc closes
        close.setOnAction(event -> onClose.run());
        HBox buttons = new HBox(add, close);
        buttons.getStyleClass().add("form-buttons");

        getStyleClass().addAll("card", "form");
        getChildren().addAll(title, Forms.field("Part number *", numberRow), details, buttons);
    }

    void open(int serviceOrderId) {
        this.serviceOrderId = serviceOrderId;
        clear();
    }

    private void clear() {
        partNumber.clear();
        clearPart();
        partNumber.requestFocus();
    }

    private void findPart() {
        try {
            Part found = service.findPart(partNumber.getText());
            partNumber.setText(found.partNumber());
            part = found;
            name.setText(found.name());
            price.setText("Price: " + Formats.money(found.unitPrice()));
            stock.setText("In stock: " + found.stockQuantity());
            quantity.setText("1");
            showDetails(true);
            quantity.requestFocus();
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void clearPart() {
        part = null;
        showDetails(false);
    }

    private void showDetails(boolean visible) {
        Forms.show(details, visible);
        Forms.show(add, visible);
    }

    private void add() {
        try {
            int count = Forms.number(quantity.getText(), "Quantity");
            int left = service.addPart(serviceOrderId, part.partId(), count);
            String message = "Added " + count + " × " + part.partNumber() + ". " + left + " left in stock.";
            clear();
            onAdded.accept(message);
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e); // nothing typed is lost
        }
    }
}
