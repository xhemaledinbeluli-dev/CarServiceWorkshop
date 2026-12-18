package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.Vehicle;
import com.xhemaledinbeluli.service.CustomerService;
import com.xhemaledinbeluli.service.VehicleService;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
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

/** The Vehicles screen: search, list, register, edit and delete (FR-03). */
class VehicleView extends BorderPane {

    private final VehicleService service;
    private final VehicleForm form;

    private final TextField search = new TextField();
    private final TableView<Vehicle> table = new TableView<>();
    private final Label count = new Label();
    private final Notice notice = new Notice();

    private TableColumn<Vehicle, Integer> yearColumn;
    private TableColumn<Vehicle, String> fuelColumn;

    private boolean refreshing; // true while the list is being filled, so no row counts as clicked

    VehicleView(VehicleService service, CustomerService customers) {
        this.service = service;
        this.form = new VehicleForm(service, customers, this::vehicleChanged, this::closeForm);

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
            List<Vehicle> vehicles = service.search(search.getText());
            Vehicle selected = table.getSelectionModel().getSelectedItem();

            refreshing = true;
            table.getSelectionModel().clearSelection();
            table.getItems().setAll(vehicles);
            if (selected != null) {
                vehicles.stream()
                        .filter(vehicle -> vehicle.getVehicleId() == selected.getVehicleId())
                        .findFirst()
                        .ifPresent(table.getSelectionModel()::select);
            }
            count.setText(vehicles.size() == 1 ? "1 vehicle" : vehicles.size() + " vehicles");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        } finally {
            refreshing = false;
        }
    }

    private HBox buildHeader() {
        Label title = new Label("Vehicles");
        title.getStyleClass().add("screen-title");

        Button add = new Button("+ New vehicle");
        add.getStyleClass().add("primary-button");
        add.setOnAction(event -> {
            table.getSelectionModel().clearSelection();
            openForm(new Vehicle());
        });

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox header = new HBox(title, notice, space, add);
        header.getStyleClass().add("header");
        return header;
    }

    private HBox buildSearchBar() {
        search.setPromptText("Search by plate, VIN, make, model or owner");
        search.getStyleClass().add("search");
        search.setOnAction(event -> refresh());

        // search while typing: wait until the user stops for a moment
        PauseTransition typing = new PauseTransition(Duration.millis(300));
        typing.setOnFinished(event -> Platform.runLater(this::refresh));
        search.textProperty().addListener((text, before, after) -> typing.playFromStart());

        HBox bar = new HBox(search);
        bar.getStyleClass().add("search-bar");
        return bar;
    }

    private void buildTable() {
        TableColumn<Vehicle, String> plate = Tables.column("Plate", Vehicle::getPlateNumber);
        plate.setMinWidth(110);
        TableColumn<Vehicle, String> makeAndModel = Tables.column("Vehicle", Vehicle::getMakeAndModel);
        makeAndModel.setMinWidth(150);
        TableColumn<Vehicle, Integer> year = Tables.column("Year", Vehicle::getYear);
        yearColumn = year;
        year.setMinWidth(70);
        year.setMaxWidth(70);
        TableColumn<Vehicle, String> fuel = Tables.column("Fuel", Vehicle::getFuelType);
        fuelColumn = fuel;
        fuel.setMinWidth(80);
        fuel.setMaxWidth(90);
        TableColumn<Vehicle, String> mileage = Tables.column("Mileage", v -> String.format("%,d km", v.getMileage()));
        mileage.setMinWidth(105);
        mileage.setMaxWidth(120);
        TableColumn<Vehicle, String> owner = Tables.column("Owner", Vehicle::getOwnerName);
        owner.setMinWidth(120);

        table.getColumns().add(plate);
        table.getColumns().add(makeAndModel);
        table.getColumns().add(year);
        table.getColumns().add(fuel);
        table.getColumns().add(mileage);
        table.getColumns().add(owner);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No vehicles found."));
        table.getStyleClass().add("card");

        table.getSelectionModel().selectedItemProperty().addListener((row, before, selected) -> {
            if (selected != null && !refreshing) {
                editVehicle(selected.getVehicleId());
            }
        });
    }

    private void editVehicle(int vehicleId) {
        try {
            openForm(service.findById(vehicleId)); // load it fresh, in case it changed
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void openForm(Vehicle vehicle) {
        try {
            form.open(vehicle);
            setRight(form);
            showDetailColumns(false); // the form shows them, and the table needs the space
            form.focusFirstField();
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void closeForm() {
        setRight(null);
        showDetailColumns(true);
        table.getSelectionModel().clearSelection();
    }

    private void showDetailColumns(boolean visible) {
        yearColumn.setVisible(visible);
        fuelColumn.setVisible(visible);
    }

    /** Called by the form after a vehicle was saved or deleted. */
    private void vehicleChanged(String message) {
        closeForm();
        refresh();
        notice.show(message);
    }
}
