package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.Customer;
import com.xhemaledinbeluli.service.CustomerService;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.function.Consumer;

/** The panel on the right of the Customers screen: adds a new customer or edits one. */
class CustomerForm extends VBox {

    private final CustomerService service;
    private final Consumer<String> onChanged; // receives the message for the user
    private final Runnable onClose;

    private final Label title = new Label();
    private final TextField firstName = new TextField();
    private final TextField lastName = new TextField();
    private final TextField phone = new TextField();
    private final TextField email = new TextField();
    private final TextField address = new TextField();
    private final CheckBox active = new CheckBox("Active customer");
    private final Button delete = new Button("Delete");

    private Customer customer;

    CustomerForm(CustomerService service, Consumer<String> onChanged, Runnable onClose) {
        this.service = service;
        this.onChanged = onChanged;
        this.onClose = onClose;

        title.getStyleClass().add("form-title");
        phone.setPromptText("+383 44 123 456");
        email.setPromptText("name@example.com");
        address.setPromptText("Street, city");

        Button save = new Button("Save");
        save.getStyleClass().add("primary-button");
        save.setDefaultButton(true); // Enter saves
        save.setOnAction(event -> save());

        Button cancel = new Button("Cancel");
        cancel.setCancelButton(true); // Esc closes
        cancel.setOnAction(event -> onClose.run());

        delete.getStyleClass().add("danger-button");
        delete.setOnAction(event -> delete());

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox buttons = new HBox(save, cancel, space, delete);
        buttons.getStyleClass().add("form-buttons");

        getStyleClass().addAll("card", "form");
        getChildren().addAll(
                title,
                field("First name *", firstName),
                field("Last name *", lastName),
                field("Phone *", phone),
                field("Email", email),
                field("Address", address),
                active,
                buttons);
    }

    /** Fills the form. A customer with id 0 is a new one. */
    void open(Customer customer) {
        this.customer = customer;
        boolean isNew = customer.getCustomerId() == 0;

        title.setText(isNew ? "New customer" : "Edit customer");
        firstName.setText(customer.getFirstName());
        lastName.setText(customer.getLastName());
        phone.setText(customer.getPhone());
        email.setText(customer.getEmail());
        address.setText(customer.getAddress());
        active.setSelected(customer.isActive());

        // these two only make sense for a customer who is already saved
        show(active, !isNew);
        show(delete, !isNew);
    }

    void focusFirstField() {
        firstName.requestFocus();
    }

    private void save() {
        customer.setFirstName(firstName.getText());
        customer.setLastName(lastName.getText());
        customer.setPhone(phone.getText());
        customer.setEmail(email.getText());
        customer.setAddress(address.getText());
        customer.setActive(active.isSelected());
        try {
            service.save(customer);
            onChanged.accept(customer.getFullName() + " was saved.");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e); // the form stays open, so nothing typed is lost
        }
    }

    private void delete() {
        String question = "Delete " + customer.getFullName() + "?\n\n"
                + "A customer who has vehicles is only made inactive, so the service history is kept.";
        if (!Dialogs.confirm(question, "Delete")) {
            return;
        }
        try {
            boolean deleted = service.delete(customer.getCustomerId());
            onChanged.accept(customer.getFullName()
                    + (deleted ? " was deleted." : " has vehicles, so the customer was made inactive."));
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private static VBox field(String text, TextField input) {
        Label label = new Label(text);
        label.setLabelFor(input);
        label.getStyleClass().add("field-label");
        VBox box = new VBox(label, input);
        box.getStyleClass().add("field");
        return box;
    }

    private static void show(Region node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible); // a hidden node takes no space
    }
}
