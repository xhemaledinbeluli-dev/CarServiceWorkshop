package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.MonthRevenue;
import com.xhemaledinbeluli.model.ServiceCount;
import com.xhemaledinbeluli.model.Statistics;
import com.xhemaledinbeluli.service.StatisticsService;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** The Statistics screen: four key numbers, the money per month and the most requested services. */
class StatisticsView extends BorderPane {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
    private static final int BAR_WIDTH = 24;

    private final StatisticsService service;

    private final Label received = new Label();
    private final Label stillToPay = new Label();
    private final Label averageOrder = new Label();
    private final Label carsInWorkshop = new Label();

    private final NumberAxis moneyAxis = hiddenAxis();
    private final CategoryAxis monthAxis = new CategoryAxis();
    private final BarChart<String, Number> months = new BarChart<>(monthAxis, moneyAxis);
    private final NumberAxis timesAxis = hiddenAxis();
    private final CategoryAxis serviceAxis = new CategoryAxis();
    private final BarChart<Number, String> services = new BarChart<>(timesAxis, serviceAxis);

    StatisticsView(StatisticsService service) {
        this.service = service;

        keepBarsThin(months, monthAxis);
        keepBarsThin(services, serviceAxis);
        months.getStyleClass().add("bars-up");
        services.getStyleClass().add("bars-right");
        Label title = new Label("Statistics");
        title.getStyleClass().add("screen-title");
        HBox header = new HBox(title);
        header.getStyleClass().add("header");
        HBox numbers = new HBox(
                tile("Received this month", received),
                tile("Still to pay (completed)", stillToPay),
                tile("Average finished order", averageOrder),
                tile("Cars in the workshop", carsInWorkshop));
        numbers.getStyleClass().add("tiles");

        HBox charts = new HBox(
                chartCard("Money received per month", months),
                chartCard("Most requested services", services));
        charts.getStyleClass().add("tiles");

        getStyleClass().add("screen");
        setTop(new VBox(header, numbers));
        setCenter(charts);
    }

    void refresh() {
        try {
            Statistics numbers = service.findKeyNumbers();
            received.setText(Formats.money(numbers.receivedThisMonth()));
            stillToPay.setText(Formats.money(numbers.stillToPay()));
            averageOrder.setText(Formats.money(numbers.averageOrder()));
            carsInWorkshop.setText(String.valueOf(numbers.carsInWorkshop()));
            showMonths(service.findRevenuePerMonth());
            showServices(service.findTopServices());
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void showMonths(List<MonthRevenue> rows) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (MonthRevenue row : rows) {
            XYChart.Data<String, Number> bar = new XYChart.Data<>(row.month().format(MONTH), row.received());
            bar.setNode(barWithValue(Formats.money(row.received()), bar.getXValue(), true));
            series.getData().add(bar);
        }
        monthAxis.getCategories().setAll(rows.stream().map(row -> row.month().format(MONTH)).toList());
        leaveRoomForValue(moneyAxis, rows.stream().mapToDouble(row -> row.received().doubleValue()).max().orElse(0));
        months.getData().setAll(List.of(series));
    }

    private void showServices(List<ServiceCount> rows) {
        XYChart.Series<Number, String> series = new XYChart.Series<>();
        for (ServiceCount row : rows.reversed()) { // the axis starts at the bottom, so the first one comes last
            XYChart.Data<Number, String> bar = new XYChart.Data<>(row.times(), row.service());
            bar.setNode(barWithValue(String.valueOf(row.times()), row.service(), false));
            series.getData().add(bar);
        }
        serviceAxis.getCategories().setAll(rows.reversed().stream().map(ServiceCount::service).toList());
        leaveRoomForValue(timesAxis, rows.stream().mapToDouble(ServiceCount::times).max().orElse(0));
        services.getData().setAll(List.of(series));
    }

    /** A bar with its value next to its end, so no numbers are needed on the axis. */
    private static StackPane barWithValue(String value, String name, boolean upright) {
        Label label = new Label(value);
        label.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        label.getStyleClass().add("bar-value");
        // the label is placed outside the bar, and moves with it when the window changes
        label.setManaged(false);
        StackPane bar = new StackPane(label);
        bar.layoutBoundsProperty().addListener((bounds, before, size) -> {
            label.autosize();
            if (upright) {
                label.relocate((size.getWidth() - label.getWidth()) / 2, -label.getHeight() - 4);
            } else {
                label.relocate(size.getWidth() + 6, (size.getHeight() - label.getHeight()) / 2);
            }
        });
        Tooltip.install(bar, new Tooltip(name + ": " + value));
        return bar;
    }

    /** The bars stay 24 pixels wide in every window size; the rest of the space is empty. */
    private static void keepBarsThin(BarChart<?, ?> chart, CategoryAxis axis) {
        chart.setBarGap(0);
        axis.categorySpacingProperty().addListener((spacing, before, width) ->
                chart.setCategoryGap(Math.max(4, width.doubleValue() - BAR_WIDTH)));
    }

    /** The axis is a little longer than the longest bar, so its value fits too. */
    private static void leaveRoomForValue(NumberAxis axis, double longest) {
        axis.setUpperBound(longest == 0 ? 1 : longest * 1.15);
        axis.setTickUnit(axis.getUpperBound());
    }

    private static NumberAxis hiddenAxis() {
        NumberAxis axis = new NumberAxis();
        axis.setAutoRanging(false);
        axis.setTickLabelsVisible(false);
        axis.setTickMarkVisible(false);
        axis.setMinorTickVisible(false);
        axis.setOpacity(0);
        return axis;
    }

    private static VBox tile(String text, Label number) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        number.getStyleClass().add("tile-number");
        VBox tile = new VBox(label, number);
        tile.getStyleClass().addAll("card", "tile");
        shareWidth(tile);
        return tile;
    }

    private static VBox chartCard(String text, BarChart<?, ?> chart) {
        Label title = new Label(text);
        title.getStyleClass().add("section-title");
        chart.setLegendVisible(false); // only one series, so the title says what it is
        chart.setAnimated(false);
        chart.setHorizontalGridLinesVisible(false);
        chart.setVerticalGridLinesVisible(false);
        chart.setHorizontalZeroLineVisible(false);
        chart.setVerticalZeroLineVisible(false);
        chart.setMinSize(0, 0);
        VBox.setVgrow(chart, Priority.ALWAYS);
        VBox card = new VBox(title, chart);
        card.setAlignment(Pos.TOP_LEFT);
        card.getStyleClass().addAll("card", "tile");
        shareWidth(card);
        return card;
    }

    private static void shareWidth(Region box) {
        box.setPrefWidth(0);
        HBox.setHgrow(box, Priority.ALWAYS); // all boxes in a row get the same width
    }
}
