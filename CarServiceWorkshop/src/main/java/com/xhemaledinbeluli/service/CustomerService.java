package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.Customer;
import com.xhemaledinbeluli.repository.CustomerRepository;

import java.sql.SQLException;
import java.util.List;

/** Checks the input for customers, then calls the repository (FR-01, FR-02). */
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    /** Saves a new customer (id 0) or the changes to an existing one. */
    public void save(Customer customer) throws SQLException {
        CurrentUser.checkCanServeCustomers();
        check(customer);
        // FR-02: the procedures refuse a phone or email that another customer already has
        if (customer.getCustomerId() == 0) {
            customer.setCustomerId(repository.create(customer));
        } else {
            repository.update(customer);
        }
    }

    /** Returns true if the customer was deleted, false if only deactivated. */
    public boolean delete(int customerId) throws SQLException {
        CurrentUser.checkCanServeCustomers();
        return repository.delete(customerId);
    }

    public Customer findById(int customerId) throws SQLException {
        return repository.findById(customerId);
    }

    public List<Customer> search(String text, boolean includeInactive) throws SQLException {
        return repository.search(Validation.optional(text, "Search text", 100), includeInactive);
    }

    /** Cleans the fields and checks the same rules as the table dbo.Customers. */
    private void check(Customer customer) {
        customer.setFirstName(Validation.required(customer.getFirstName(), "First name", 50));
        customer.setLastName(Validation.required(customer.getLastName(), "Last name", 50));
        customer.setPhone(Validation.required(customer.getPhone(), "Phone", 20));
        customer.setEmail(Validation.optional(customer.getEmail(), "Email", 255));
        customer.setAddress(Validation.optional(customer.getAddress(), "Address", 200));

        if (!customer.getPhone().matches("[0-9+ ]{8,}")) {
            throw new IllegalArgumentException(
                    "Phone must have at least 8 characters: only digits, spaces and +.");
        }
        if (customer.getEmail() != null && !customer.getEmail().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Email must look like name@example.com.");
        }
    }
}
