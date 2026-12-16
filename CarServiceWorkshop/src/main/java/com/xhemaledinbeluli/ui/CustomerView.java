package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.Customer;
import com.xhemaledinbeluli.service.CustomerService;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.sql.SQLException;
import java.util.List;

/** The Customers screen: search, list, add, edit and delete (FR-01, FR-02). */
class CustomerView extends BorderPane {

    private final CustomerService service;
    private final CustomerForm form;

    private final TextField search = new TextField();
    private final CheckBox showInactive = new CheckBox("Show inactive");
    private final TableView<Customer> table = new TableView<>();
    private final Label count = new Label();
    private final Label notice = new Label();
    private final PauseTransition noticeTime = new PauseTransition(Duration.seconds(5));

    private boolean refreshing; // true while the list is being filled, so no row counts as clicked

    CustomerView(CustomerService service) {
        this.service = service;
        this.form = new CustomerForm(service, this::customerChanged, this::closeForm);

        buildTable();
        getStyleClass().add("screen");
        setTop(new VBox(buildHeader(), buildSearchBar()));
        setCenter(table);
        setBottom(count);
        count.getStyleClass().add("count");
        setMargin(form, new Insets(0, 0, 0, 16)); // space between the table and the form
    }

    /** Loads the list again and keeps the selected row. */
    void refresh() {
        try {
            List<Customer> customers = service.search(search.getText(), showInactive.isSelected());
            Customer selected = table.getSelectionModel().getSelectedItem();

            refreshing = true;
            table.getSelectionModel().clearSelection();
            table.getItems().setAll(customers);
            if (selected != null) {
                customers.stream()
                        .filter(customer -> customer.getCustomerId() == selected.getCustomerId())
                        .findFirst()
                        .ifPresent(table.getSelectionModel()::select);
            }
            count.setText(customers.size() == 1 ? "1 customer" : customers.size() + " customers");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        } finally {
            refreshing = false;
        }
    }

    private HBox buildHeader() {
        Label title = new Label("Customers");
        title.getStyleClass().add("screen-title");

        notice.getStyleClass().add("notice");
        notice.setVisible(false);
        noticeTime.setOnFinished(event -> notice.setVisible(false));

        Button add = new Button("+ New customer");
        add.getStyleClass().add("primary-button");
        add.setOnAction(event -> {
            table.getSelectionModel().clearSelection();
            openForm(new Customer());
        });

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox header = new HBox(title, notice, space, add);
        header.getStyleClass().add("header");
        return header;
    }

    private HBox buildSearchBar() {
        search.setPromptText("Search by name, phone or email");
        search.getStyleClass().add("search");
        search.setOnAction(event -> refresh());

        // search while typing: wait until the user stops for a moment
        PauseTransition typing = new PauseTransition(Duration.millis(300));
        typing.setOnFinished(event -> Platform.runLater(this::refresh));
        search.textProperty().addListener((text, before, after) -> typing.playFromStart());

        showInactive.setOnAction(event -> refresh());

        HBox bar = new HBox(search, showInactive);
        bar.getStyleClass().add("search-bar");
        return bar;
    }

    private void buildTable() {
        TableColumn<Customer, String> status =
                Tables.column("Status", customer -> customer.isActive() ? "Active" : "Inactive");
        status.setCellFactory(column -> new StatusCell());
        status.setMinWidth(100);
        status.setMaxWidth(100);

        // when space is short, the email is cut before the name and the phone
        TableColumn<Customer, String> name = Tables.column("Name", Customer::getFullName);
        name.setMinWidth(130);
        TableColumn<Customer, String> phone = Tables.column("Phone", Customer::getPhone);
        phone.setMinWidth(140);
        TableColumn<Customer, String> email = Tables.column("Email", Customer::getEmail);
        email.setPrefWidth(200);

        table.getColumns().add(name);
        table.getColumns().add(phone);
        table.getColumns().add(email);
        table.getColumns().add(status);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No customers found."));
        table.getStyleClass().add("card");

        table.getSelectionModel().selectedItemProperty().addListener((row, before, selected) -> {
            if (selected != null && !refreshing) {
                editCustomer(selected.getCustomerId());
            }
        });
    }

    private void editCustomer(int customerId) {
        try {
            // the list has no address, so load the whole customer first
            openForm(service.findById(customerId));
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void openForm(Customer customer) {
        form.open(customer);
        setRight(form);
        form.focusFirstField();
    }

    private void closeForm() {
        setRight(null);
        table.getSelectionModel().clearSelection();
    }

    /** Called by the form after a customer was saved or deleted. */
    private void customerChanged(String message) {
        closeForm();
        refresh();
        notice.setText(message);
        notice.setVisible(true);
        noticeTime.playFromStart();
    }

    /** Shows the status as a small coloured label. */
    private static class StatusCell extends TableCell<Customer, String> {

        @Override
        protected void updateItem(String status, boolean empty) {
            super.updateItem(status, empty);
            if (empty || status == null) {
                setGraphic(null);
                return;
            }
            Label label = new Label(status);
            label.getStyleClass().addAll("status", "status-" + status.toLowerCase());
            setGraphic(label);
        }
    }
}
