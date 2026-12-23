package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.Employee;
import com.xhemaledinbeluli.model.LoginAccount;
import com.xhemaledinbeluli.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database access for the employees. */
public class EmployeeRepository {

    /** The mechanics who can be given work. */
    public List<Employee> findActiveMechanics() throws SQLException {
        String sql = """
                SELECT EmployeeId, FirstName, LastName, [Role]
                FROM dbo.Employees
                WHERE [Role] = N'Mechanic' AND IsActive = 1
                ORDER BY FirstName, LastName
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            List<Employee> mechanics = new ArrayList<>();
            while (row.next()) {
                mechanics.add(readEmployee(row));
            }
            return mechanics;
        }
    }

    /** The active employee with this email, or null. Inactive employees are not found, so they cannot log in. */
    public LoginAccount findForLogin(String email) throws SQLException {
        String sql = """
                SELECT EmployeeId, FirstName, LastName, [Role], PasswordHash
                FROM dbo.Employees
                WHERE Email = ? AND IsActive = 1
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setNString(1, email);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? new LoginAccount(readEmployee(row), row.getNString("PasswordHash")) : null;
            }
        }
    }

    /** Returns false if no active employee has this email. */
    public boolean updatePasswordHash(String email, String passwordHash) throws SQLException {
        String sql = "UPDATE dbo.Employees SET PasswordHash = ? WHERE Email = ? AND IsActive = 1";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement update = connection.prepareStatement(sql)) {
            update.setNString(1, passwordHash);
            update.setNString(2, email);
            return update.executeUpdate() == 1;
        }
    }

    private static Employee readEmployee(ResultSet row) throws SQLException {
        return new Employee(
                row.getInt("EmployeeId"),
                row.getNString("FirstName"),
                row.getNString("LastName"),
                Role.fromDatabase(row.getNString("Role")));
    }
}
