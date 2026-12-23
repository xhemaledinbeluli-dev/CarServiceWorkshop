package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.MechanicReportRow;
import com.xhemaledinbeluli.model.PartReportRow;
import com.xhemaledinbeluli.service.ReportService;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.function.Function;

/** The Reports screen: the work per mechanic and the revenue per part (FR-12). */
class ReportView extends BorderPane {

    private final ReportService service;

    private final TableView<MechanicReportRow> mechanics = new TableView<>();
    private final TableView<PartReportRow> parts = new TableView<>();

    ReportView(ReportService service) {
        this.service = service;

        Label title = new Label("Reports");
        title.getStyleClass().add("screen-title");
        HBox header = new HBox(title);
        header.getStyleClass().add("header");
        Label hint = new Label("All orders are counted, except the cancelled ones.");
        hint.getStyleClass().add("count");

        addColumn(mechanics, "Mechanic", 150, MechanicReportRow::mechanic);
        addColumn(mechanics, "Specialization", 170, MechanicReportRow::specialization);
        addColumn(mechanics, "Jobs", 70, MechanicReportRow::jobs);
        addColumn(mechanics, "Hours", 80, row -> row.hours().toPlainString());
        addColumn(mechanics, "Labour billed", 120, row -> Formats.money(row.laborBilled()));
        setUp(mechanics, "No work yet.");

        addColumn(parts, "Rank", 60, PartReportRow::rank);
        addColumn(parts, "Number", 110, PartReportRow::partNumber);
        addColumn(parts, "Part", 180, PartReportRow::name);
        addColumn(parts, "Used", 65, PartReportRow::unitsUsed);
        addColumn(parts, "Revenue", 105, row -> Formats.money(row.revenue()));
        addColumn(parts, "Share", 75, row -> row.sharePercent() == null ? "" : row.sharePercent() + " %");
        addColumn(parts, "Running total", 115, row -> Formats.money(row.runningTotal()));
        setUp(parts, "No parts were used yet.");

        VBox sections = new VBox(section("Work per mechanic"), mechanics, section("Revenue per part"), parts);
        sections.getStyleClass().add("sections");
        getStyleClass().add("screen");
        setTop(header);
        setCenter(sections);
        setBottom(hint);
    }

    void refresh() {
        try {
            mechanics.getItems().setAll(service.findMechanicWork());
            parts.getItems().setAll(service.findPartRevenue());
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private static <R, V> void addColumn(TableView<R> table, String title, double minWidth,
                                         Function<R, V> value) {
        TableColumn<R, V> column = Tables.column(title, value);
        column.setMinWidth(minWidth);
        table.getColumns().add(column);
    }

    private static <R> void setUp(TableView<R> table, String emptyText) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label(emptyText));
        table.getStyleClass().addAll("card", "read-only-table");
        VBox.setVgrow(table, Priority.ALWAYS); // both tables share the free height
    }

    private static Label section(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }
}
