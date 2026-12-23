package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.PaymentMethod;
import com.xhemaledinbeluli.repository.PaymentRepository;

import java.math.BigDecimal;
import java.sql.SQLException;

/** Payments (FR-07). */
public class PaymentService {

    private final PaymentRepository repository;

    public PaymentService(PaymentRepository repository) {
        this.repository = repository;
    }

    /**
     * Saves a payment, received by the current user (UC-03).
     * The procedure checks the rules: the order is completed, and the amount is more than 0
     * and not higher than the open balance.
     */
    public void record(int serviceOrderId, BigDecimal amount, PaymentMethod method) throws SQLException {
        CurrentUser.checkCanServeCustomers();
        if (method == null) {
            throw new IllegalArgumentException("Choose the payment method.");
        }
        repository.record(serviceOrderId, amount, method, CurrentUser.get().employeeId());
    }
}
