package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.Part;
import com.xhemaledinbeluli.model.ServiceType;
import com.xhemaledinbeluli.model.StaffMember;
import com.xhemaledinbeluli.repository.CustomerRepository;
import com.xhemaledinbeluli.repository.EmployeeRepository;
import com.xhemaledinbeluli.repository.MakeRepository;
import com.xhemaledinbeluli.repository.PartRepository;
import com.xhemaledinbeluli.repository.PaymentRepository;
import com.xhemaledinbeluli.repository.ReportRepository;
import com.xhemaledinbeluli.repository.ServiceOrderRepository;
import com.xhemaledinbeluli.repository.ServiceTypeRepository;
import com.xhemaledinbeluli.repository.StatisticsRepository;
import com.xhemaledinbeluli.repository.VehicleRepository;
import com.xhemaledinbeluli.service.CurrentUser;
import com.xhemaledinbeluli.service.CustomerService;
import com.xhemaledinbeluli.service.EmployeeService;
import com.xhemaledinbeluli.service.LoginService;
import com.xhemaledinbeluli.service.PartService;
import com.xhemaledinbeluli.service.PaymentService;
import com.xhemaledinbeluli.service.ReportService;
import com.xhemaledinbeluli.service.ServiceOrderService;
import com.xhemaledinbeluli.service.ServiceTypeService;
import com.xhemaledinbeluli.service.StatisticsService;
import com.xhemaledinbeluli.service.VehicleService;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Predicate;

/** Starts the app: tests the database, shows the login, and then the screens for the role of the employee. */
public class GarageFlowApp extends Application {

    /** The look of the whole app: src/main/resources/style.css */
    static final String STYLESHEET = GarageFlowApp.class.getResource("/style.css").toExternalForm();

    private final EmployeeRepository employees = new EmployeeRepository();
    private final PartRepository parts = new PartRepository();
    private final ServiceTypeRepository serviceTypes = new ServiceTypeRepository();
    private final LoginService loginService = new LoginService(employees);
    private final CustomerService customerService = new CustomerService(new CustomerRepository());
    private final VehicleService vehicleService = new VehicleService(new VehicleRepository(), new MakeRepository());
    private final ServiceOrderService orderService = new ServiceOrderService(new ServiceOrderRepository(),
            serviceTypes, employees, parts);
    private final PaymentService paymentService = new PaymentService(new PaymentRepository());
    private final PartService partService = new PartService(parts);
    private final ServiceTypeService serviceTypeService = new ServiceTypeService(serviceTypes);
    private final EmployeeService employeeService = new EmployeeService(employees);
    private final ReportService reportService = new ReportService(new ReportRepository());
    private final StatisticsService statisticsService = new StatisticsService(new StatisticsRepository());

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
        if (CurrentUser.isManager()) {
            addManagerScreens(mainView);
        }

        scene.setRoot(mainView);
        mainView.openFirstScreen();
    }

    /** The stock, the catalogue, the employees, the reports and the statistics (FR-10, FR-11, FR-12). */
    private void addManagerScreens(MainView mainView) {
        ManagerView<Part> stock = new ManagerView<>("Parts", "+ New part", "Low stock only",
                partService::findAll, new PartForm(partService));
        stock.addColumn(Tables.column("Number", Part::partNumber), 110);
        stock.addColumn(Tables.column("Part", Part::name), 160);
        stock.addColumn(Tables.column("Price", part -> Formats.money(part.unitPrice())), 90);
        stock.addColumn(Tables.column("In stock", Part::stockQuantity), 80);
        stock.addColumnHiddenWithForm(Tables.column("Reorder level", Part::reorderLevel), 115);
        stock.addColumnHiddenWithForm(Tables.column("To order",
                part -> part.suggestedOrder() == 0 ? "" : String.valueOf(part.suggestedOrder())), 85);
        mainView.addScreen("Parts", "icon-parts", stock, stock::refresh);

        ManagerView<ServiceType> services = new ManagerView<>("Services", "+ New service", "Show inactive",
                serviceTypeService::findAll, new ServiceTypeForm(serviceTypeService));
        services.addColumn(Tables.column("Service", ServiceType::name), 180);
        services.addColumn(Tables.column("Price", type -> Formats.money(type.standardPrice())), 100);
        services.addColumn(Tables.column("Usual hours", type -> type.standardHours().toPlainString()), 95);
        services.addColumn(activeColumn(ServiceType::active), 100);
        mainView.addScreen("Services", "icon-services", services, services::refresh);

        ManagerView<StaffMember> staff = new ManagerView<>("Employees", "+ New employee", "Show inactive",
                employeeService::findAll, new EmployeeForm(employeeService));
        staff.addColumn(Tables.column("Name", StaffMember::fullName), 130);
        staff.addColumn(Tables.column("Role", StaffMember::role), 95);
        staff.addColumnHiddenWithForm(Tables.column("Email", StaffMember::email), 210);
        staff.addColumnHiddenWithForm(Tables.column("Phone", StaffMember::phone), 135);
        staff.addColumn(activeColumn(StaffMember::active), 100);
        mainView.addScreen("Employees", "icon-employees", staff, staff::refresh);

        ReportView reports = new ReportView(reportService);
        mainView.addScreen("Reports", "icon-reports", reports, reports::refresh);

        StatisticsView statistics = new StatisticsView(statisticsService);
        mainView.addScreen("Statistics", "icon-statistics", statistics, statistics::refresh);
    }

    private static <R> TableColumn<R, String> activeColumn(Predicate<R> isActive) {
        TableColumn<R, String> column = Tables.column("Status", row -> isActive.test(row) ? "Active" : "Inactive");
        column.setCellFactory(cell -> new StatusCell<>());
        return column;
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
