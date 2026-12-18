package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.Customer;
import com.xhemaledinbeluli.model.Make;
import com.xhemaledinbeluli.model.Vehicle;
import com.xhemaledinbeluli.model.VehicleModel;
import com.xhemaledinbeluli.service.CustomerService;
import com.xhemaledinbeluli.service.VehicleService;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;

/** The panel on the right of the Vehicles screen: registers a new vehicle or edits one (FR-03). */
class VehicleForm extends VBox {

    private final VehicleService service;
    private final CustomerService customers;
    private final Consumer<String> onChanged; // receives the message for the user

    private final Label title = new Label();
    private final ComboBox<Customer> owner = new ComboBox<>();
    private final ComboBox<Make> make = new ComboBox<>();
    private final ComboBox<VehicleModel> model = new ComboBox<>();
    private final TextField plate = new TextField();
    private final TextField vin = new TextField();
    private final TextField year = new TextField();
    private final ComboBox<String> fuel = new ComboBox<>();
    private final TextField mileage = new TextField();
    private final Label mileageHint = new Label("Changed only by service orders.");
    private final Button delete = new Button("Delete");

    private Vehicle vehicle;

    VehicleForm(VehicleService service, CustomerService customers, Consumer<String> onChanged, Runnable onClose) {
        this.service = service;
        this.customers = customers;
        this.onChanged = onChanged;

        title.getStyleClass().add("form-title");
        owner.setPromptText("Choose the owner");
        owner.setConverter(new StringConverter<>() {
            @Override
            public String toString(Customer customer) {
                return customer == null ? "" : customer.getFullName() + "  ·  " + customer.getPhone();
            }

            @Override
            public Customer fromString(String text) {
                return null; // the list is not editable, so this is never used
            }
        });
        make.setPromptText("Make");
        model.setPromptText("Model");
        // the model list shows only the models of the chosen make
        make.valueProperty().addListener((value, before, chosen) -> loadModels(chosen));
        fuel.getItems().setAll(Vehicle.FUEL_TYPES);
        fuel.setPromptText("Fuel");
        plate.setPromptText("01-234-AB");
        vin.setPromptText("17 characters");
        year.setPromptText("2018");
        mileage.setPromptText("km");
        mileageHint.getStyleClass().add("field-hint");
        mileageHint.setWrapText(true);
        for (ComboBox<?> box : List.of(owner, make, model, fuel)) {
            box.setMaxWidth(Double.MAX_VALUE);
            showPromptWhenEmpty(box);
        }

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
                field("Owner *", owner),
                row(field("Make *", make), field("Model *", model)),
                row(field("Plate number *", plate), field("Year *", year)),
                field("VIN *", vin),
                row(field("Fuel *", fuel), field("Mileage (km) *", mileage, mileageHint)),
                buttons);
    }

    /** Fills the form. A vehicle with id 0 is a new one. */
    void open(Vehicle vehicle) throws SQLException {
        this.vehicle = vehicle;
        boolean isNew = vehicle.getVehicleId() == 0;
        title.setText(isNew ? "New vehicle" : "Edit vehicle");

        loadOwners(vehicle);
        make.getItems().setAll(service.findAllMakes());
        make.setValue(find(make.getItems(), m -> m.makeId() == vehicle.getMakeId()));
        model.setValue(find(model.getItems(), m -> m.modelId() == vehicle.getModelId()));

        plate.setText(vehicle.getPlateNumber());
        vin.setText(vehicle.getVin());
        year.setText(isNew ? "" : String.valueOf(vehicle.getYear()));
        fuel.setValue(vehicle.getFuelType());
        mileage.setText(isNew ? "" : String.valueOf(vehicle.getMileage()));

        // after registration the mileage only changes through service orders (UC-01)
        mileage.setDisable(!isNew);
        show(mileageHint, !isNew);
        show(delete, !isNew);
    }

    void focusFirstField() {
        owner.requestFocus();
    }

    /** Active customers, plus the current owner even if that customer was made inactive. */
    private void loadOwners(Vehicle vehicle) throws SQLException {
        List<Customer> list = customers.search(null, false);
        if (vehicle.getCustomerId() != 0 && find(list, c -> c.getCustomerId() == vehicle.getCustomerId()) == null) {
            list.add(customers.findById(vehicle.getCustomerId()));
        }
        owner.getItems().setAll(list);
        owner.setValue(find(list, c -> c.getCustomerId() == vehicle.getCustomerId()));
    }

    private void loadModels(Make chosen) {
        model.getItems().clear();
        if (chosen == null) {
            return;
        }
        try {
            model.getItems().setAll(service.findModels(chosen.makeId()));
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void save() {
        try {
            vehicle.setCustomerId(owner.getValue() == null ? 0 : owner.getValue().getCustomerId());
            vehicle.setModelId(model.getValue() == null ? 0 : model.getValue().modelId());
            vehicle.setPlateNumber(plate.getText());
            vehicle.setVin(vin.getText());
            vehicle.setYear(number(year.getText(), "Year"));
            vehicle.setFuelType(fuel.getValue());
            vehicle.setMileage(number(mileage.getText(), "Mileage"));

            service.save(vehicle);
            onChanged.accept("The vehicle " + vehicle.getPlateNumber() + " was saved.");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e); // the form stays open, so nothing typed is lost
        }
    }

    private void delete() {
        String question = "Delete the vehicle " + vehicle.getPlateNumber() + "?\n\n"
                + "This cannot be undone. A vehicle with service orders cannot be deleted.";
        if (!Dialogs.confirm(question, "Delete")) {
            return;
        }
        try {
            service.delete(vehicle);
            onChanged.accept("The vehicle " + vehicle.getPlateNumber() + " was deleted.");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    /**
     * Reads a whole number. Spaces, dots and commas are allowed, so "125 000" works.
     * An empty field gives -1, so the service reports it in the same order as the other fields.
     */
    private static int number(String text, String fieldName) {
        String digits = text == null ? "" : text.replaceAll("[\\s.,]", "");
        if (digits.isEmpty()) {
            return -1;
        }
        if (!digits.matches("\\d{1,9}")) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
        return Integer.parseInt(digits);
    }

    private static <T> T find(List<T> items, java.util.function.Predicate<T> test) {
        return items.stream().filter(test).findFirst().orElse(null);
    }

    /**
     * JavaFX hides a ComboBox's prompt text after its value was set back to null.
     * This cell shows the prompt again whenever nothing is chosen.
     */
    private static <T> void showPromptWhenEmpty(ComboBox<T> box) {
        box.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                boolean nothingChosen = empty || item == null;
                if (nothingChosen) {
                    setText(box.getPromptText());
                } else {
                    setText(box.getConverter() == null ? item.toString() : box.getConverter().toString(item));
                }
                pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("prompt"), nothingChosen);
            }
        });
    }

    private static VBox field(String text, Node input, Node... below) {
        Label label = new Label(text);
        label.setLabelFor(input);
        label.getStyleClass().add("field-label");
        VBox box = new VBox(label, input);
        box.getChildren().addAll(below);
        box.getStyleClass().add("field");
        return box;
    }

    /** Two fields side by side, each taking half of the width. */
    private static HBox row(VBox left, VBox right) {
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        left.setPrefWidth(0);
        right.setPrefWidth(0);
        HBox row = new HBox(left, right);
        row.setAlignment(javafx.geometry.Pos.TOP_LEFT);
        row.getStyleClass().add("field-row");
        return row;
    }

    private static void show(Region node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible); // a hidden node takes no space
    }
}
