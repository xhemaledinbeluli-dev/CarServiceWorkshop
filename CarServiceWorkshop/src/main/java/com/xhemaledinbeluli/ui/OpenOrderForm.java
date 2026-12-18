package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.Vehicle;
import com.xhemaledinbeluli.service.ServiceOrderService;
import com.xhemaledinbeluli.service.VehicleService;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.converter.LocalDateStringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.function.Consumer;

/** The panel that opens a service order (UC-01): find the car by its plate, then describe the visit. */
class OpenOrderForm extends VBox {

    private final ServiceOrderService orders;
    private final VehicleService vehicles;
    private final Consumer<String> onOpened; // receives the message for the user

    private final TextField plate = new TextField();
    private final Label vehicleName = new Label();
    private final Label vehicleOwner = new Label();
    private final Label lastMileage = new Label();
    private final TextField mileage = new TextField();
    private final TextArea complaint = new TextArea();
    private final DatePicker promisedDate = new DatePicker();
    private final Button save = new Button("Open order");
    private final VBox details; // hidden until a vehicle is found

    private Vehicle vehicle;

    OpenOrderForm(ServiceOrderService orders, VehicleService vehicles, Consumer<String> onOpened, Runnable onClose) {
        this.orders = orders;
        this.vehicles = vehicles;
        this.onOpened = onOpened;

        Label title = new Label("Open service order");
        title.getStyleClass().add("form-title");

        plate.setPromptText("01-234-AB");
        plate.setOnAction(event -> findVehicle()); // Enter searches
        // another plate means another car, so the old details must not stay on the screen
        plate.textProperty().addListener((text, before, after) -> clearVehicle());
        Button find = new Button("Find");
        find.setOnAction(event -> findVehicle());
        HBox.setHgrow(plate, Priority.ALWAYS);
        HBox plateRow = new HBox(plate, find);
        plateRow.getStyleClass().add("field-row");

        vehicleName.getStyleClass().add("info-title");
        VBox info = new VBox(vehicleName, vehicleOwner, lastMileage);
        info.getStyleClass().add("info-box");

        mileage.setPromptText("km");
        complaint.setPromptText("What is wrong with the car?");
        complaint.setWrapText(true);
        complaint.setPrefRowCount(3);
        setUpPromisedDate();

        details = new VBox(
                info,
                Forms.field("Current mileage (km) *", mileage),
                Forms.field("Customer's complaint *", complaint),
                Forms.field("Promised date *", promisedDate));
        details.getStyleClass().add("form-fields");

        save.getStyleClass().add("primary-button");
        save.setDefaultButton(true); // Enter saves
        save.setOnAction(event -> save());
        Button cancel = new Button("Cancel");
        cancel.setCancelButton(true); // Esc closes
        cancel.setOnAction(event -> onClose.run());
        HBox buttons = new HBox(save, cancel);
        buttons.getStyleClass().add("form-buttons");

        getStyleClass().addAll("card", "form");
        getChildren().addAll(title, Forms.field("Plate number *", plateRow), details, buttons);
    }

    /** Empties the form for a new order. */
    void open() {
        plate.clear();
        clearVehicle();
        complaint.clear();
        promisedDate.setValue(LocalDate.now());
    }

    void focusFirstField() {
        plate.requestFocus();
    }

    private void setUpPromisedDate() {
        promisedDate.setConverter(new LocalDateStringConverter(Formats.DATE, Formats.DATE));
        promisedDate.setEditable(false); // the date is picked in the calendar, so it is always a real date
        promisedDate.setMaxWidth(Double.MAX_VALUE);
        promisedDate.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate day, boolean empty) {
                super.updateItem(day, empty);
                setDisable(empty || day.isBefore(LocalDate.now())); // past days cannot be clicked
            }
        });
    }

    private void findVehicle() {
        try {
            Vehicle found = vehicles.findByPlate(plate.getText());
            plate.setText(found.getPlateNumber());
            vehicle = found;
            vehicleName.setText(found.getMakeAndModel() + " · " + found.getYear() + " · " + found.getFuelType());
            vehicleOwner.setText("Owner: " + found.getOwnerName());
            lastMileage.setText("Last mileage: " + Formats.mileage(found.getMileage()));
            showDetails(true);
            mileage.requestFocus();
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void clearVehicle() {
        vehicle = null;
        mileage.clear();
        showDetails(false);
    }

    private void showDetails(boolean visible) {
        Forms.show(details, visible);
        Forms.show(save, visible);
    }

    private void save() {
        try {
            int orderNumber = orders.open(
                    vehicle.getVehicleId(),
                    Forms.number(mileage.getText(), "Mileage"),
                    complaint.getText(),
                    promisedDate.getValue());
            onOpened.accept("Service order #" + orderNumber + " was opened for " + vehicle.getPlateNumber()
                    + ".\n\nWrite this number on the key tag.");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e); // the form stays open, so nothing typed is lost
        }
    }
}
