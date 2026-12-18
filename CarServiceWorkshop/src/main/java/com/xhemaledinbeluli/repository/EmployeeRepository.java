package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Reads the employees. */
public class EmployeeRepository {

    /** The mechanics who can be given work. */
    public List<Employee> findActiveMechanics() throws SQLException {
        String sql = """
                SELECT EmployeeId, FirstName, LastName
                FROM dbo.Employees
                WHERE [Role] = N'Mechanic' AND IsActive = 1
                ORDER BY FirstName, LastName
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            List<Employee> mechanics = new ArrayList<>();
            while (row.next()) {
                mechanics.add(new Employee(
                        row.getInt("EmployeeId"),
                        row.getNString("FirstName"),
                        row.getNString("LastName")));
            }
            return mechanics;
        }
    }
}
