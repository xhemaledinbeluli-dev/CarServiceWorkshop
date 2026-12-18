package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.repository.CustomerRepository;
import com.xhemaledinbeluli.repository.EmployeeRepository;
import com.xhemaledinbeluli.repository.MakeRepository;
import com.xhemaledinbeluli.repository.PartRepository;
import com.xhemaledinbeluli.repository.PaymentRepository;
import com.xhemaledinbeluli.repository.ServiceOrderRepository;
import com.xhemaledinbeluli.repository.ServiceTypeRepository;
import com.xhemaledinbeluli.repository.VehicleRepository;
import com.xhemaledinbeluli.service.CustomerService;
import com.xhemaledinbeluli.service.PaymentService;
import com.xhemaledinbeluli.service.ServiceOrderService;
import com.xhemaledinbeluli.service.VehicleService;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.SQLException;

/** Starts the app: tests the database, builds the screens and shows the main window. */
public class GarageFlowApp extends Application {

    /** The look of the whole app: src/main/resources/style.css */
    static final String STYLESHEET = GarageFlowApp.class.getResource("/style.css").toExternalForm();

    @Override
    public void start(Stage stage) {
        if (!databaseIsReady()) {
            Platform.exit();
            return;
        }

        CustomerService customerService = new CustomerService(new CustomerRepository());
        VehicleService vehicleService = new VehicleService(new VehicleRepository(), new MakeRepository());
        ServiceOrderService orderService = new ServiceOrderService(new ServiceOrderRepository(),
                new ServiceTypeRepository(), new EmployeeRepository(), new PartRepository());
        PaymentService paymentService = new PaymentService(new PaymentRepository());

        MainView mainView = new MainView();
        OrderDetailsView orderDetails = new OrderDetailsView(orderService, paymentService, mainView::openFirstScreen);
        ServiceOrderView orders = new ServiceOrderView(orderService, vehicleService,
                orderNumber -> openOrder(mainView, orderDetails, orderNumber));
        CustomerView customers = new CustomerView(customerService);
        VehicleView vehicles = new VehicleView(vehicleService, customerService);

        mainView.addScreen("Service orders", "icon-orders", orders, orders::refresh);
        mainView.addScreen("Customers", "icon-customers", customers, customers::refresh);
        mainView.addScreen("Vehicles", "icon-vehicles", vehicles, vehicles::refresh);

        Scene scene = new Scene(mainView, 1240, 720);
        scene.getStylesheets().add(STYLESHEET);
        stage.setTitle("GarageFlow");
        stage.setMinWidth(1120); // smaller than this, the form does not fit
        stage.setMinHeight(720);
        stage.setScene(scene);
        stage.show();

        mainView.openFirstScreen();
    }

    private static void openOrder(MainView mainView, OrderDetailsView orderDetails, int orderNumber) {
        try {
            orderDetails.open(orderNumber);
            mainView.showInside(orderDetails);
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    /** Opens one connection at startup, so a wrong setting is noticed at once. */
    private boolean databaseIsReady() {
        try (Connection connection = DbConnection.getConnection()) {
            System.out.println("Connected to " + connection.getCatalog());
            return true;
        } catch (SQLException | IllegalStateException e) {
            Dialogs.error(e);
            return false;
        }
    }
}
