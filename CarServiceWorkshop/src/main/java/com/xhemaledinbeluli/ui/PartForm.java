package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.Part;
import com.xhemaledinbeluli.service.PartService;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.sql.SQLException;

/** Adds a part, changes one, or adds a delivery to its stock (FR-11). */
class PartForm extends ManagerForm<Part> {

    private final PartService service;

    private final TextField number = new TextField();
    private final TextField name = new TextField();
    private final TextField price = new TextField();
    private final TextField reorderLevel = new TextField();
    private final TextField quantity = new TextField();
    private final Label quantityHint = new Label();

    private Part part; // null: a new part

    PartForm(PartService service) {
        this.service = service;
        quantityHint.getStyleClass().add("field-hint");
        VBox quantityField = Forms.field("Quantity received", quantity, quantityHint);
        build(
                Forms.field("Part number *", number),
                Forms.field("Name *", name),
                Forms.row(Forms.field("Price (€) *", price), Forms.field("Reorder level *", reorderLevel)),
                quantityField);
    }

    @Override
    void open(Part part) {
        this.part = part;
        boolean isNew = part == null;
        setTitle(isNew ? "New part" : "Edit part");
        number.setText(isNew ? "" : part.partNumber());
        name.setText(isNew ? "" : part.name());
        price.setText(isNew ? "" : part.unitPrice().toPlainString());
        reorderLevel.setText(isNew ? "5" : String.valueOf(part.reorderLevel()));
        quantity.setText("");
        quantityHint.setText(isNew ? "The first stock. Empty means 0."
                : "In stock: " + part.stockQuantity() + ". The number is added to it. Empty means nothing arrived.");
        quantityHint.setWrapText(true);
        number.requestFocus();
    }

    @Override
    protected String save() throws SQLException {
        int received = Math.max(0, Forms.number(quantity.getText(), "Quantity")); // an empty field gives -1
        Part typed = new Part(
                part == null ? 0 : part.partId(),
                number.getText(),
                name.getText(),
                Forms.decimal(price.getText(), "Price", 8, 2),
                received, // only used for a new part
                Forms.number(reorderLevel.getText(), "Reorder level"),
                0);
        service.save(typed, received);
        return name.getText().strip() + " was saved.";
    }
}
