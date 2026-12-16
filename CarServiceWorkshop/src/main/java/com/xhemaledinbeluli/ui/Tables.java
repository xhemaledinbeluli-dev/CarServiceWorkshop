package com.xhemaledinbeluli.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.TableColumn;

import java.util.function.Function;

/** Helper for the tables on every screen. */
final class Tables {

    private Tables() {
    }

    /** A column that shows one value of each row, for example column("Phone", Customer::getPhone). */
    static <R, V> TableColumn<R, V> column(String title, Function<R, V> value) {
        TableColumn<R, V> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        return column;
    }
}
