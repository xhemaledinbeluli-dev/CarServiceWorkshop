package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.ServiceType;
import com.xhemaledinbeluli.service.ServiceTypeService;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.sql.SQLException;

/** Adds or changes a service of the catalogue (FR-11). */
class ServiceTypeForm extends ManagerForm<ServiceType> {

    private final ServiceTypeService service;

    private final TextField name = new TextField();
    private final TextField price = new TextField();
    private final TextField hours = new TextField();
    private final CheckBox active = new CheckBox("Active service");

    private ServiceType type; // null: a new service

    ServiceTypeForm(ServiceTypeService service) {
        this.service = service;
        Label hint = new Label("A new price is only for new work. Old orders keep their price.");
        hint.getStyleClass().add("field-hint");
        hint.setWrapText(true);
        build(
                Forms.field("Name *", name),
                Forms.row(Forms.field("Price (€) *", price), Forms.field("Usual hours *", hours)),
                hint,
                active);
    }

    @Override
    void open(ServiceType type) {
        this.type = type;
        boolean isNew = type == null;
        setTitle(isNew ? "New service" : "Edit service");
        name.setText(isNew ? "" : type.name());
        price.setText(isNew ? "" : type.standardPrice().toPlainString());
        hours.setText(isNew ? "" : type.standardHours().toPlainString());
        active.setSelected(isNew || type.active());
        Forms.show(active, !isNew);
        name.requestFocus();
    }

    @Override
    protected String save() throws SQLException {
        service.save(new ServiceType(
                type == null ? 0 : type.serviceTypeId(),
                name.getText(),
                Forms.decimal(price.getText(), "Price", 8, 2),
                Forms.decimal(hours.getText(), "Hours", 3, 1),
                active.isSelected()));
        return name.getText().strip() + " was saved.";
    }
}
