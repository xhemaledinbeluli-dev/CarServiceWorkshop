package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.Employee;
import com.xhemaledinbeluli.model.Role;

/**
 * The employee who is logged in, and what this person may do.
 * The screens use the "can" methods to hide buttons. The services use the "check" methods,
 * so an action is refused even if a button is shown by mistake.
 */
public final class CurrentUser {

    private static Employee employee; // null: nobody is logged in

    private CurrentUser() {
    }

    public static Employee get() {
        if (employee == null) {
            throw new IllegalStateException("Log in first.");
        }
        return employee;
    }

    /** Customers, vehicles, opening and completing orders, payments. */
    public static boolean canServeCustomers() {
        return get().role() == Role.ADVISOR || get().role() == Role.MANAGER;
    }

    /** Adding work and parts to an order. */
    public static boolean canRepairCars() {
        return get().role() == Role.MECHANIC || get().role() == Role.MANAGER;
    }

    /** Stock, catalogue, employees and reports. */
    public static boolean isManager() {
        return get().role() == Role.MANAGER;
    }

    static void checkCanServeCustomers() {
        if (!canServeCustomers()) {
            throw new IllegalStateException("Only an advisor or a manager can do this.");
        }
    }

    static void checkCanRepairCars() {
        if (!canRepairCars()) {
            throw new IllegalStateException("Only a mechanic or a manager can do this.");
        }
    }

    static void checkIsManager() {
        if (!isManager()) {
            throw new IllegalStateException("Only a manager can do this.");
        }
    }

    static void set(Employee loggedIn) {
        employee = loggedIn;
    }
}
