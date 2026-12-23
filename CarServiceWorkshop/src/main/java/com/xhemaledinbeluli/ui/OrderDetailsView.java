package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.OrderPartLine;
import com.xhemaledinbeluli.model.OrderServiceLine;
import com.xhemaledinbeluli.model.ServiceOrderTotal;
import com.xhemaledinbeluli.service.CurrentUser;
import com.xhemaledinbeluli.service.PaymentService;
import com.xhemaledinbeluli.service.ServiceOrderService;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.SQLException;

/** One service order with its work, its parts, its totals and its payment (FR-05, FR-06, FR-07). */
class OrderDetailsView extends BorderPane {

    private final ServiceOrderService service;
    private final Runnable onBack;
    private final AddWorkForm workForm;
    private final AddPartForm partForm;
    private final PaymentForm paymentForm;

    private final Label title = new Label();
    private final StatusLabel status = new StatusLabel("Open");
    private final Notice notice = new Notice();
    private final Label car = new Label();
    private final Label visit = new Label();
    private final Label complaint = new Label();
    private final TableView<OrderServiceLine> work = new TableView<>();
    private final TableView<OrderPartLine> parts = new TableView<>();
    private final Label laborTotal = new Label();
    private final Label partsTotal = new Label();
    private final Label total = new Label();
    private final Label paid = new Label();
    private final Label balance = new Label();
    private final Button addWork = new Button("+ Add work");
    private final Button addPart = new Button("+ Add part");
    private final Button complete = new Button("Complete order");
    private final Button pay = new Button("Take payment");

    private ServiceOrderTotal order;

    OrderDetailsView(ServiceOrderService service, PaymentService payments, Runnable onBack) {
        this.service = service;
        this.onBack = onBack;
        this.workForm = new AddWorkForm(service, this::lineAdded, this::closeForm);
        this.partForm = new AddPartForm(service, this::lineAdded, this::closeForm);
        this.paymentForm = new PaymentForm(payments, this::paymentSaved, this::closeForm);

        addWork.setOnAction(event -> openWorkForm());
        addPart.setOnAction(event -> openPartForm());
        complete.getStyleClass().add("primary-button");
        complete.setOnAction(event -> complete());
        pay.getStyleClass().add("primary-button");
        pay.setOnAction(event -> openPaymentForm());
        buildTables();

        VBox lines = new VBox(
                sectionHeader("Work", addWork), work,
                sectionHeader("Parts", addPart), parts);
        lines.getStyleClass().add("sections");

        getStyleClass().add("screen");
        setTop(new VBox(buildHeader(), buildInfo()));
        setCenter(lines);
        setBottom(buildTotals());
        Insets space = new Insets(14, 0, 0, 16); // space above the form and between it and the tables
        setMargin(workForm, space);
        setMargin(partForm, space);
        setMargin(paymentForm, space);
    }

    /** Shows one order. */
    void open(int serviceOrderId) throws SQLException {
        load(serviceOrderId);
        notice.setVisible(false); // a message about another order must not stay
        closeForm();
    }

    /** Reads everything from the database again, so the totals and the status are always the saved ones. */
    private void load(int serviceOrderId) throws SQLException {
        order = service.findById(serviceOrderId);
        work.getItems().setAll(service.findServices(serviceOrderId));
        parts.getItems().setAll(service.findParts(serviceOrderId));

        title.setText("Order #" + order.serviceOrderId());
        status.show(Formats.status(order.status()));
        car.setText(order.vehicle() + " · " + order.plateNumber());
        visit.setText(order.customer() + " · " + order.phone()
                + " · " + Formats.mileage(order.mileageIn())
                + " · Promised " + order.promisedDate().format(Formats.DATE));
        complaint.setText("Complaint: " + order.complaint());
        complaint.setTooltip(new Tooltip(order.complaint())); // the whole text, if it is too long for the box
        laborTotal.setText("Work: " + Formats.money(order.laborTotal()));
        partsTotal.setText("Parts: " + Formats.money(order.partsTotal()));
        total.setText("Total: " + Formats.money(order.total()));
        paid.setText("Paid: " + Formats.money(order.paid()));
        balance.setText("To pay: " + Formats.money(order.balance()));

        // the buttons depend on the status and the role (the services and the procedures check them too)
        boolean canChange = order.status().equals("Open") || order.status().equals("InProgress");
        Forms.show(addWork, canChange && CurrentUser.canRepairCars());
        Forms.show(addPart, canChange && CurrentUser.canRepairCars());
        Forms.show(complete, canChange && CurrentUser.canServeCustomers());

        // only a completed order can be paid
        Forms.show(pay, order.status().equals("Completed") && CurrentUser.canServeCustomers());
        Forms.show(paid, !canChange);
        Forms.show(balance, !canChange);
    }

    private HBox buildHeader() {
        Button back = new Button("← Back");
        back.setOnAction(event -> onBack.run());
        title.getStyleClass().add("screen-title");
        title.setMinWidth(Region.USE_PREF_SIZE);
        status.setMinWidth(Region.USE_PREF_SIZE);

        HBox header = new HBox(back, title, status, notice, space(), complete, pay);
        complete.setMinWidth(Region.USE_PREF_SIZE);
        pay.setMinWidth(Region.USE_PREF_SIZE);
        header.getStyleClass().add("header");
        return header;
    }

    private VBox buildInfo() {
        car.getStyleClass().add("info-title");
        complaint.setWrapText(true);
        complaint.setMaxHeight(60); // at most 3 lines
        VBox info = new VBox(car, visit, complaint);
        info.getStyleClass().addAll("card", "order-info");
        return info;
    }

    private HBox buildTotals() {
        total.getStyleClass().add("total-amount");
        balance.getStyleClass().add("total-amount");
        HBox totals = new HBox(space(), laborTotal, partsTotal, total, paid, balance);
        totals.getStyleClass().add("totals");
        return totals;
    }

    private void buildTables() {
        TableColumn<OrderServiceLine, String> serviceName = Tables.column("Service", OrderServiceLine::serviceName);
        serviceName.setMinWidth(180);
        TableColumn<OrderServiceLine, String> mechanic = Tables.column("Mechanic", OrderServiceLine::mechanic);
        mechanic.setMinWidth(110);
        work.getColumns().add(serviceName);
        work.getColumns().add(mechanic);
        work.getColumns().add(narrow(Tables.column("Hours", line -> line.laborHours().toPlainString()), 70));
        work.getColumns().add(narrow(Tables.column("Price", line -> Formats.money(line.price())), 100));
        setUp(work, "No work yet.");

        TableColumn<OrderPartLine, String> name = Tables.column("Part", OrderPartLine::name);
        name.setMinWidth(120);
        parts.getColumns().add(narrow(Tables.column("Number", OrderPartLine::partNumber), 110));
        parts.getColumns().add(name);
        parts.getColumns().add(narrow(Tables.column("Qty", line -> String.valueOf(line.quantity())), 55));
        parts.getColumns().add(narrow(Tables.column("Unit price", line -> Formats.money(line.unitPrice())), 90));
        parts.getColumns().add(narrow(Tables.column("Total", line -> Formats.money(line.lineTotal())), 100));
        setUp(parts, "No parts yet.");
    }

    private static <R> void setUp(TableView<R> table, String emptyText) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label(emptyText));
        table.getStyleClass().addAll("card", "read-only-table");
        table.setFocusTraversable(false);
        table.setMinHeight(90);
        table.setPrefHeight(150);
        VBox.setVgrow(table, Priority.ALWAYS); // both tables share the free height
    }

    private static <R> TableColumn<R, String> narrow(TableColumn<R, String> column, double width) {
        column.setMinWidth(width);
        column.setMaxWidth(width);
        return column;
    }

    private static HBox sectionHeader(String text, Button button) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        HBox header = new HBox(label, space(), button);
        header.getStyleClass().add("section-header");
        return header;
    }

    /** An empty node that pushes the next ones to the right. */
    private static Region space() {
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        return space;
    }

    private void openWorkForm() {
        try {
            setRight(workForm);
            workForm.open(order.serviceOrderId());
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void openPartForm() {
        setRight(partForm);
        partForm.open(order.serviceOrderId());
    }

    private void openPaymentForm() {
        setRight(paymentForm);
        paymentForm.open(order);
    }

    private void closeForm() {
        setRight(null);
    }

    /** Called by the forms after work or a part was added. */
    private void lineAdded(String message) {
        try {
            load(order.serviceOrderId());
            notice.show(message);
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    /** Called by the form after a payment was saved. */
    private void paymentSaved(BigDecimal amount) {
        try {
            load(order.serviceOrderId());
            closeForm();
            notice.show(order.status().equals("Closed")
                    ? "Paid in full. The order is closed."
                    : Formats.money(amount) + " was saved. " + Formats.money(order.balance()) + " is still to pay.");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void complete() {
        String question = "Complete order #" + order.serviceOrderId() + "?\n\n"
                + "After this, no work or parts can be added.";
        if (!Dialogs.confirm(question, "Complete")) {
            return;
        }
        try {
            service.complete(order.serviceOrderId());
            load(order.serviceOrderId());
            closeForm();
            notice.show(order.status().equals("Closed")
                    ? "The car is ready. Nothing to pay, so the order is closed."
                    : "The order is completed. The car is ready.");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }
}
