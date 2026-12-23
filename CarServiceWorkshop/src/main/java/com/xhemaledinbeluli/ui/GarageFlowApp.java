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
import com.xhemaledinbeluli.service.CurrentUser;
import com.xhemaledinbeluli.service.CustomerService;
import com.xhemaledinbeluli.service.LoginService;
import com.xhemaledinbeluli.service.PaymentService;
import com.xhemaledinbeluli.service.ServiceOrderService;
import com.xhemaledinbeluli.service.VehicleService;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.SQLException;

/** Starts the app: tests the database, shows the login, and then the screens for the role of the employee. */
public class GarageFlowApp extends Application {

    /** The look of the whole app: src/main/resources/style.css */
    static final String STYLESHEET = GarageFlowApp.class.getResource("/style.css").toExternalForm();

    private final EmployeeRepository employees = new EmployeeRepository();
    private final LoginService loginService = new LoginService(employees);
    private final CustomerService customerService = new CustomerService(new CustomerRepository());
    private final VehicleService vehicleService = new VehicleService(new VehicleRepository(), new MakeRepository());
    private final ServiceOrderService orderService = new ServiceOrderService(new ServiceOrderRepository(),
            new ServiceTypeRepository(), employees, new PartRepository());
    private final PaymentService paymentService = new PaymentService(new PaymentRepository());

    private final Scene scene = new Scene(new Region(), 1240, 720);

    @Override
    public void start(Stage stage) {
        if (!databaseIsReady()) {
            Platform.exit();
            return;
        }

        scene.getStylesheets().add(STYLESHEET);
        showLogin();
        stage.setTitle("GarageFlow");
        stage.setMinWidth(1120); // smaller than this, the form does not fit
        stage.setMinHeight(720);
        stage.setScene(scene);
        stage.show();
    }

    /** JavaFX calls this when the window is closed. */
    @Override
    public void stop() {
        DbConnection.closePool();
    }

    private void showLogin() {
        scene.setRoot(new LoginView(loginService, this::showMainView));
    }

    private void logOut() {
        loginService.logOut();
        showLogin();
    }

    /** Builds new screens after every login, so nothing from the previous user stays open. */
    private void showMainView() {
        MainView mainView = new MainView(CurrentUser.get(), this::logOut);
        OrderDetailsView orderDetails = new OrderDetailsView(orderService, paymentService, mainView::openFirstScreen);
        ServiceOrderView orders = new ServiceOrderView(orderService, vehicleService,
                orderNumber -> openOrder(mainView, orderDetails, orderNumber));
        mainView.addScreen("Service orders", "icon-orders", orders, orders::refresh);

        if (CurrentUser.canServeCustomers()) {
            CustomerView customers = new CustomerView(customerService);
            VehicleView vehicles = new VehicleView(vehicleService, customerService);
            mainView.addScreen("Customers", "icon-customers", customers, customers::refresh);
            mainView.addScreen("Vehicles", "icon-vehicles", vehicles, vehicles::refresh);
            VehicleHistoryView history = new VehicleHistoryView(vehicleService, orderService);
            mainView.addScreen("Vehicle history", "icon-history", history, history::refresh);
        }

        scene.setRoot(mainView);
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
