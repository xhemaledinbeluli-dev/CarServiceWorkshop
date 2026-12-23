package com.xhemaledinbeluli.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * A screen of the manager: a table with a filter, and a form to add or change a row (FR-10, FR-11).
 * Parts, services and employees use this class with their own columns and their own form.
 */
class ManagerView<R> extends BorderPane {

    /** Reads the rows. The filter is the checkbox above the table. */
    interface Loader<R> {
        List<R> load(boolean filterOn) throws SQLException;
    }

    private final Loader<R> loader;
    private final ManagerForm<R> form;

    private final TableView<R> table = new TableView<>();
    private final List<TableColumn<R, ?>> hiddenWithForm = new ArrayList<>();
    private final CheckBox filter;
    private final Label count = new Label();
    private final Notice notice = new Notice();

    ManagerView(String title, String addText, String filterText, Loader<R> loader, ManagerForm<R> form) {
        this.loader = loader;
        this.form = form;
        this.filter = new CheckBox(filterText);
        form.setActions(this::saved, this::closeForm);
        filter.setOnAction(event -> refresh());

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("screen-title");
        Button add = new Button(addText);
        add.getStyleClass().add("primary-button");
        add.setOnAction(event -> openForm(null));
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox header = new HBox(titleLabel, notice, space, add);
        header.getStyleClass().add("header");
        HBox filterBar = new HBox(filter);
        filterBar.getStyleClass().add("search-bar");

        buildTable();
        count.getStyleClass().add("count");
        getStyleClass().add("screen");
        setTop(new VBox(header, filterBar));
        setCenter(table);
        setBottom(count);
        setMargin(form, new Insets(0, 0, 0, 16)); // space between the table and the form
    }

    void addColumn(TableColumn<R, ?> column, double minWidth) {
        column.setMinWidth(minWidth);
        table.getColumns().add(column);
    }

    /** A column that makes room when the form is open, because the form shows the same value. */
    void addColumnHiddenWithForm(TableColumn<R, ?> column, double minWidth) {
        addColumn(column, minWidth);
        hiddenWithForm.add(column);
    }

    void refresh() {
        try {
            List<R> rows = loader.load(filter.isSelected());
            table.getItems().setAll(rows);
            count.setText(rows.size() == 1 ? "1 row" : rows.size() + " rows");
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void buildTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Nothing to show."));
        table.getStyleClass().add("card");
        // a click or Enter on a row opens the form
        table.setRowFactory(view -> {
            TableRow<R> row = new TableRow<>();
            row.setOnMouseClicked(event -> openRow(row.getItem()));
            return row;
        });
        table.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                openRow(table.getSelectionModel().getSelectedItem());
            }
        });
    }

    private void openRow(R row) {
        if (row != null) { // null: a click on an empty row
            openForm(row);
        }
    }

    private void openForm(R row) {
        if (row == null) {
            table.getSelectionModel().clearSelection();
        }
        form.open(row);
        setRight(form);
        hiddenWithForm.forEach(column -> column.setVisible(false));
    }

    private void closeForm() {
        setRight(null);
        hiddenWithForm.forEach(column -> column.setVisible(true));
        table.getSelectionModel().clearSelection();
    }

    private void saved(String message) {
        closeForm();
        refresh();
        notice.show(message);
    }
}
