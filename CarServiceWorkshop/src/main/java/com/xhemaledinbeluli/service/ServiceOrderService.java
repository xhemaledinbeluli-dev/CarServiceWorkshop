package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.Employee;
import com.xhemaledinbeluli.model.OrderPartLine;
import com.xhemaledinbeluli.model.OrderServiceLine;
import com.xhemaledinbeluli.model.Part;
import com.xhemaledinbeluli.model.ServiceOrderTotal;
import com.xhemaledinbeluli.model.ServiceType;
import com.xhemaledinbeluli.model.Visit;
import com.xhemaledinbeluli.repository.EmployeeRepository;
import com.xhemaledinbeluli.repository.PartRepository;
import com.xhemaledinbeluli.repository.ServiceOrderRepository;
import com.xhemaledinbeluli.repository.ServiceTypeRepository;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Service orders, their work and their parts (FR-04, FR-05, FR-06, FR-08, FR-09).
 * Only the role and missing input are checked here. The stored procedures check the rules,
 * for example the status of the order, the stock and the mileage.
 */
public class ServiceOrderService {

    private final ServiceOrderRepository orders;
    private final ServiceTypeRepository serviceTypes;
    private final EmployeeRepository employees;
    private final PartRepository parts;

    public ServiceOrderService(ServiceOrderRepository orders, ServiceTypeRepository serviceTypes,
                               EmployeeRepository employees, PartRepository parts) {
        this.orders = orders;
        this.serviceTypes = serviceTypes;
        this.employees = employees;
        this.parts = parts;
    }

    /** Opens an order and returns its number (UC-01). */
    public int open(int vehicleId, int mileage, String complaint, LocalDate promisedDate) throws SQLException {
        CurrentUser.checkCanServeCustomers();
        if (mileage < 0) {
            throw new IllegalArgumentException("Enter the current mileage.");
        }
        if (promisedDate == null) {
            throw new IllegalArgumentException("Choose the promised date.");
        }
        String text = Validation.optional(complaint, "Complaint", 500);
        return orders.open(vehicleId, CurrentUser.get().employeeId(), mileage, text, promisedDate);
    }

    public List<ServiceOrderTotal> findActive() throws SQLException {
        return orders.findActive();
    }

    /** The cars that should be finished already (FR-08). */
    public List<ServiceOrderTotal> findLate() throws SQLException {
        return orders.findLate();
    }

    /** Every visit of a vehicle with its work and its parts (FR-09). */
    public List<Visit> findHistory(int vehicleId) throws SQLException {
        return orders.findHistory(vehicleId);
    }

    public ServiceOrderTotal findById(int serviceOrderId) throws SQLException {
        ServiceOrderTotal order = orders.findById(serviceOrderId);
        if (order == null) {
            throw new IllegalStateException("This service order no longer exists.");
        }
        return order;
    }

    public List<OrderServiceLine> findServices(int serviceOrderId) throws SQLException {
        return orders.findServices(serviceOrderId);
    }

    public List<OrderPartLine> findParts(int serviceOrderId) throws SQLException {
        return orders.findParts(serviceOrderId);
    }

    public List<ServiceType> findServiceTypes() throws SQLException {
        return serviceTypes.findActive();
    }

    public List<Employee> findMechanics() throws SQLException {
        return employees.findActiveMechanics();
    }

    public Part findPart(String partNumber) throws SQLException {
        Part part = parts.findByNumber(Validation.required(partNumber, "Part number", 30));
        if (part == null) {
            throw new IllegalArgumentException("Part not found.");
        }
        return part;
    }

    /** Adds work to an order. A null price means the catalogue price. */
    public void addService(int serviceOrderId, ServiceType type, Employee mechanic, BigDecimal hours, BigDecimal price)
            throws SQLException {
        CurrentUser.checkCanRepairCars();
        if (type == null) {
            throw new IllegalArgumentException("Choose the service.");
        }
        if (mechanic == null) {
            throw new IllegalArgumentException("Choose the mechanic.");
        }
        orders.addService(serviceOrderId, type.serviceTypeId(), mechanic.employeeId(), hours, price);
    }

    /** Adds a part to an order (UC-02). Returns how many are left in stock. */
    public int addPart(int serviceOrderId, int partId, int quantity) throws SQLException {
        CurrentUser.checkCanRepairCars();
        return orders.addPart(serviceOrderId, partId, quantity);
    }

    public void complete(int serviceOrderId) throws SQLException {
        CurrentUser.checkCanServeCustomers();
        orders.complete(serviceOrderId);
    }
}
