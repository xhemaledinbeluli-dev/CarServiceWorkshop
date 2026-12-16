package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.Customer;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** Database access for customers. It calls the stored procedures and checks nothing itself. */
public class CustomerRepository {

    /** Saves a new customer and returns the new id. */
    public int create(Customer customer) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             CallableStatement call = connection.prepareCall("{call dbo.usp_Customer_Create(?, ?, ?, ?, ?, ?)}")) {
            call.setNString(1, customer.getFirstName());
            call.setNString(2, customer.getLastName());
            call.setNString(3, customer.getPhone());
            call.setNString(4, customer.getEmail());
            call.setNString(5, customer.getAddress());
            call.registerOutParameter(6, Types.INTEGER); // @NewCustomerId
            call.execute();
            return call.getInt(6);
        }
    }

    public void update(Customer customer) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             CallableStatement call = connection.prepareCall("{call dbo.usp_Customer_Update(?, ?, ?, ?, ?, ?, ?)}")) {
            call.setInt(1, customer.getCustomerId());
            call.setNString(2, customer.getFirstName());
            call.setNString(3, customer.getLastName());
            call.setNString(4, customer.getPhone());
            call.setNString(5, customer.getEmail());
            call.setNString(6, customer.getAddress());
            call.setBoolean(7, customer.isActive());
            call.execute();
        }
    }

    /**
     * Deletes a customer. The procedure only deactivates a customer who has vehicles.
     * Returns true if the customer is really gone, false if only deactivated.
     */
    public boolean delete(int customerId) throws SQLException {
        try (Connection connection = DbConnection.getConnection()) {
            try (CallableStatement call = connection.prepareCall("{call dbo.usp_Customer_Delete(?)}")) {
                call.setInt(1, customerId);
                call.execute();
            }
            String sql = "SELECT 1 FROM dbo.Customers WHERE CustomerId = ?";
            try (PreparedStatement query = connection.prepareStatement(sql)) {
                query.setInt(1, customerId);
                try (ResultSet row = query.executeQuery()) {
                    return !row.next();
                }
            }
        }
    }

    /** One customer with all the details, including the address. */
    public Customer findById(int customerId) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             CallableStatement call = connection.prepareCall("{call dbo.usp_Customer_GetById(?)}")) {
            call.setInt(1, customerId);
            try (ResultSet row = call.executeQuery()) {
                row.next(); // always there: the procedure throws an error if the customer does not exist
                Customer customer = readCustomer(row);
                customer.setAddress(row.getNString("Address"));
                return customer;
            }
        }
    }

    /** Customers whose name, phone or email contains the text. A null text means all of them. */
    public List<Customer> search(String text, boolean includeInactive) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             CallableStatement call = connection.prepareCall("{call dbo.usp_Customer_Search(?, ?)}")) {
            call.setNString(1, text);
            call.setBoolean(2, includeInactive);
            List<Customer> customers = new ArrayList<>();
            try (ResultSet row = call.executeQuery()) {
                while (row.next()) {
                    customers.add(readCustomer(row));
                }
            }
            return customers;
        }
    }

    /** Reads the columns that both procedures return. */
    private Customer readCustomer(ResultSet row) throws SQLException {
        Customer customer = new Customer();
        customer.setCustomerId(row.getInt("CustomerId"));
        customer.setFirstName(row.getNString("FirstName"));
        customer.setLastName(row.getNString("LastName"));
        customer.setPhone(row.getNString("Phone"));
        customer.setEmail(row.getNString("Email"));
        customer.setActive(row.getBoolean("IsActive"));
        return customer;
    }
}
