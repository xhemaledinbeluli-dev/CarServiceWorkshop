package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.OrderPartLine;
import com.xhemaledinbeluli.model.OrderServiceLine;
import com.xhemaledinbeluli.model.ServiceOrderTotal;
import com.xhemaledinbeluli.model.Vehicle;
import com.xhemaledinbeluli.model.Visit;
import com.xhemaledinbeluli.service.ServiceOrderService;
import com.xhemaledinbeluli.service.VehicleService;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.List;

/** The Vehicle history screen: every visit of one car, found by its plate number (FR-09). */
class VehicleHistoryView extends BorderPane {

    private final VehicleService vehicles;
    private final ServiceOrderService orders;

    private final TextField plate = new TextField();
    private final Label car = new Label();
    private final Label owner = new Label();
    private final VBox info = new VBox(car, owner);
    private final VBox visits = new VBox();
    private final ScrollPane scroll = new ScrollPane(visits);
    private final Label count = new Label();

    VehicleHistoryView(VehicleService vehicles, ServiceOrderService orders) {
        this.vehicles = vehicles;
        this.orders = orders;

        Label title = new Label("Vehicle history");
        title.getStyleClass().add("screen-title");
        HBox header = new HBox(title);
        header.getStyleClass().add("header");

        plate.setPromptText("Plate number, for example 01-234-AB");
        plate.getStyleClass().add("search");
        plate.setOnAction(event -> find()); // Enter searches
        // another plate means another car, so the old history must not stay on the screen
        plate.textProperty().addListener((text, before, after) -> showResult(false));
        Button find = new Button("Find");
        find.setOnAction(event -> find());
        HBox searchBar = new HBox(plate, find);
        searchBar.getStyleClass().add("search-bar");

        car.getStyleClass().add("info-title");
        info.getStyleClass().addAll("card", "order-info");
        visits.getStyleClass().add("visits");
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        count.getStyleClass().add("count");

        getStyleClass().add("screen");
        setTop(new VBox(header, searchBar, info));
        setCenter(scroll);
        setBottom(count);
        showResult(false);
    }

    /** Called each time the screen is opened. A car that is already shown is loaded again. */
    void refresh() {
        if (info.isVisible()) {
            find();
        }
        plate.requestFocus();
    }

    private void find() {
        try {
            Vehicle vehicle = vehicles.findByPlate(plate.getText());
            List<Visit> history = orders.findHistory(vehicle.getVehicleId());

            plate.setText(vehicle.getPlateNumber());
            car.setText(vehicle.getMakeAndModel() + " · " + vehicle.getYear() + " · " + vehicle.getPlateNumber());
            owner.setText("Owner: " + vehicle.getOwnerName()
                    + " · Last mileage: " + Formats.mileage(vehicle.getMileage()));
            visits.getChildren().setAll(history.stream().map(VehicleHistoryView::visitCard).toList());
            count.setText(switch (history.size()) {
                case 0 -> "This car has no visits yet.";
                case 1 -> "1 visit";
                default -> history.size() + " visits, the newest first";
            });
            scroll.setVvalue(0); // back to the top
            showResult(true);
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void showResult(boolean visible) {
        Forms.show(info, visible);
        scroll.setVisible(visible);
        count.setVisible(visible);
    }

    private static VBox visitCard(Visit visit) {
        ServiceOrderTotal order = visit.order();
        Label title = new Label(order.openedAt().format(Formats.DATE) + " · Order #" + order.serviceOrderId()
                + " · " + Formats.mileage(order.mileageIn()));
        title.getStyleClass().add("info-title");
        Label total = new Label("Total: " + Formats.money(order.total()));
        total.getStyleClass().add("info-title");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox header = new HBox(title, new StatusLabel(Formats.status(order.status())), space, total);
        header.getStyleClass().add("visit-header");

        VBox card = new VBox(header, line("Complaint: " + order.complaint()));
        for (OrderServiceLine work : visit.work()) {
            card.getChildren().add(line("Work: " + work.serviceName() + " (" + work.mechanic() + "), "
                    + Formats.money(work.price())));
        }
        for (OrderPartLine part : visit.parts()) {
            card.getChildren().add(line("Part: " + part.quantity() + " × " + part.name() + ", "
                    + Formats.money(part.lineTotal())));
        }
        card.getStyleClass().addAll("card", "order-info");
        return card;
    }

    private static Label line(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE); // a long complaint is never cut off
        return label;
    }
}
