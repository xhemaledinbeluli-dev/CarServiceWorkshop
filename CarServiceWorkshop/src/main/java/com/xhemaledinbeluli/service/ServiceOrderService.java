package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.ServiceOrderTotal;
import com.xhemaledinbeluli.repository.ServiceOrderRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Service orders (FR-04). */
public class ServiceOrderService {

    private final ServiceOrderRepository repository;

    public ServiceOrderService(ServiceOrderRepository repository) {
        this.repository = repository;
    }

    /**
     * Opens an order and returns its number (UC-01).
     * Only missing input is checked here. The procedure checks the rules: the owner is active, the car
     * has no other active order, the mileage is not lower than before and the date is not in the past.
     */
    public int open(int vehicleId, int mileage, String complaint, LocalDate promisedDate) throws SQLException {
        if (mileage < 0) {
            throw new IllegalArgumentException("Enter the current mileage.");
        }
        if (promisedDate == null) {
            throw new IllegalArgumentException("Choose the promised date.");
        }
        String text = Validation.optional(complaint, "Complaint", 500);
        return repository.open(vehicleId, CurrentUser.getEmployeeId(), mileage, text, promisedDate);
    }

    public List<ServiceOrderTotal> findActive() throws SQLException {
        return repository.findActive();
    }
}
