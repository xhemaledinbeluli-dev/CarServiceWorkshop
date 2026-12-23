package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.ServiceOrderTotal;
import com.xhemaledinbeluli.service.CurrentUser;
import com.xhemaledinbeluli.service.ServiceOrderService;
import com.xhemaledinbeluli.service.VehicleService;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.sql.SQLException;
import java.util.List;
import java.util.function.IntConsumer;

/** The Service orders screen: the cars that are in the workshop now, and opening a new order (FR-04). */
class ServiceOrderView extends BorderPane {

    private final ServiceOrderService service;
    private final OpenOrderForm form;
    private final IntConsumer onOpenDetails; // receives the order number

    private final TableView<ServiceOrderTotal> table = new TableView<>();
    private final TableColumn<ServiceOrderTotal, String> vehicle = Tables.column("Vehicle", ServiceOrderTotal::vehicle);
    private final TableColumn<ServiceOrderTotal, String> total =
            Tables.column("Total", order -> Formats.money(order.total()));
    private final Label count = new Label();

    ServiceOrderView(ServiceOrderService service, VehicleService vehicles, IntConsumer onOpenDetails) {
        this.service = service;
        this.onOpenDetails = onOpenDetails;
        this.form = new OpenOrderForm(service, vehicles, this::orderOpened, this::closeForm);

        buildTable();
        getStyleClass().add("screen");
        setTop(buildHeader());
        setCenter(table);
        setBottom(count);
        count.getStyleClass().add("count");
        setMargin(form, new Insets(0, 0, 0, 16)); // space between the table and the form
    }

    /** Loads the active orders again. */
    void refresh() {
        try {
            List<ServiceOrderTotal> orders = service.findActive();
            table.getItems().setAll(orders);
            count.setText(orders.size() == 1 ? "1 active order" : orders.size() + " active orders");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private HBox buildHeader() {
        Label title = new Label("Service orders");
        title.getStyleClass().add("screen-title");

        Button add = new Button("+ Open order");
        add.getStyleClass().add("primary-button");
        add.setOnAction(event -> openForm());
        Forms.show(add, CurrentUser.canServeCustomers());

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox header = new HBox(title, space, add);
        header.getStyleClass().add("header");
        return header;
    }

    private void buildTable() {
        TableColumn<ServiceOrderTotal, String> number = Tables.column("No.", order -> "#" + order.serviceOrderId());
        number.setMinWidth(60);
        number.setMaxWidth(70);
        TableColumn<ServiceOrderTotal, String> plate = Tables.column("Plate", ServiceOrderTotal::plateNumber);
        plate.setMinWidth(100);
        vehicle.setMinWidth(170);
        TableColumn<ServiceOrderTotal, String> customer = Tables.column("Customer", ServiceOrderTotal::customer);
        customer.setMinWidth(110);
        TableColumn<ServiceOrderTotal, String> status =
                Tables.column("Status", order -> Formats.status(order.status()));
        status.setCellFactory(column -> new StatusCell<>());
        status.setMinWidth(115);
        status.setMaxWidth(125);
        TableColumn<ServiceOrderTotal, String> promised =
                Tables.column("Promised", order -> order.promisedDate().format(Formats.DATE));
        promised.setMinWidth(105);
        total.setMinWidth(100);

        table.getColumns().add(number);
        table.getColumns().add(plate);
        table.getColumns().add(vehicle);
        table.getColumns().add(customer);
        table.getColumns().add(status);
        table.getColumns().add(promised);
        table.getColumns().add(total);
        table.getColumns().forEach(column -> column.setSortable(false)); // always the earliest promised date first
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("There are no cars in the workshop."));
        table.getStyleClass().add("card");

        // a click or Enter on a row opens the order
        table.setRowFactory(view -> {
            TableRow<ServiceOrderTotal> row = new TableRow<>();
            row.setOnMouseClicked(event -> openDetails(row.getItem()));
            return row;
        });
        table.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                openDetails(table.getSelectionModel().getSelectedItem());
            }
        });
    }

    private void openDetails(ServiceOrderTotal order) {
        if (order != null) { // null: a click on an empty row
            onOpenDetails.accept(order.serviceOrderId());
        }
    }

    private void openForm() {
        form.open();
        setRight(form);
        showDetailColumns(false); // the table needs the space
        form.focusFirstField();
    }

    private void closeForm() {
        setRight(null);
        showDetailColumns(true);
    }

    private void showDetailColumns(boolean visible) {
        vehicle.setVisible(visible);
        total.setVisible(visible);
    }

    /** Called by the form after an order was opened. The message stays until OK, so the number can be written down. */
    private void orderOpened(String message) {
        closeForm();
        refresh();
        Dialogs.info(message);
    }
}
