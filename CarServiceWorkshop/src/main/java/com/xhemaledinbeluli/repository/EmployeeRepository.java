package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.Employee;
import com.xhemaledinbeluli.model.LoginAccount;
import com.xhemaledinbeluli.model.Role;
import com.xhemaledinbeluli.model.StaffMember;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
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

    /** The employees with all their details, for the manager. */
    public List<StaffMember> findStaff(boolean includeInactive) throws SQLException {
        String sql = """
                SELECT EmployeeId, FirstName, LastName, Email, Phone, [Role], Specialization, HireDate, IsActive
                FROM dbo.Employees
                WHERE IsActive = 1 OR ? = 1
                ORDER BY FirstName, LastName
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setBoolean(1, includeInactive);
            try (ResultSet row = query.executeQuery()) {
                List<StaffMember> staff = new ArrayList<>();
                while (row.next()) {
                    staff.add(new StaffMember(
                            row.getInt("EmployeeId"),
                            row.getNString("FirstName"),
                            row.getNString("LastName"),
                            row.getNString("Email"),
                            row.getNString("Phone"),
                            Role.fromDatabase(row.getNString("Role")),
                            row.getNString("Specialization"),
                            row.getObject("HireDate", LocalDate.class),
                            row.getBoolean("IsActive")));
                }
                return staff;
            }
        }
    }

    /** True if another employee already has this email. */
    public boolean emailExists(String email, int exceptId) throws SQLException {
        String sql = "SELECT 1 FROM dbo.Employees WHERE Email = ? AND EmployeeId <> ?";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setNString(1, email);
            query.setInt(2, exceptId);
            try (ResultSet row = query.executeQuery()) {
                return row.next();
            }
        }
    }

    public void create(StaffMember member, String passwordHash) throws SQLException {
        String sql = """
                INSERT INTO dbo.Employees
                    (FirstName, LastName, Email, Phone, [Role], Specialization, HireDate, IsActive, PasswordHash)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement insert = connection.prepareStatement(sql)) {
            setValues(insert, member, passwordHash);
            insert.executeUpdate();
        }
    }

    /** A null password hash keeps the old password. */
    public void update(StaffMember member, String passwordHash) throws SQLException {
        String sql = """
                UPDATE dbo.Employees
                SET FirstName = ?, LastName = ?, Email = ?, Phone = ?, [Role] = ?, Specialization = ?,
                    HireDate = ?, IsActive = ?, PasswordHash = ISNULL(?, PasswordHash)
                WHERE EmployeeId = ?
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement update = connection.prepareStatement(sql)) {
            setValues(update, member, passwordHash);
            update.setInt(10, member.employeeId());
            update.executeUpdate();
        }
    }

    private static void setValues(PreparedStatement statement, StaffMember member, String passwordHash)
            throws SQLException {
        statement.setNString(1, member.firstName());
        statement.setNString(2, member.lastName());
        statement.setNString(3, member.email());
        statement.setNString(4, member.phone());
        statement.setNString(5, member.role().toString());
        statement.setNString(6, member.specialization());
        statement.setObject(7, member.hireDate());
        statement.setBoolean(8, member.active());
        statement.setNString(9, passwordHash);
    }

    private static Employee readEmployee(ResultSet row) throws SQLException {
        return new Employee(
                row.getInt("EmployeeId"),
                row.getNString("FirstName"),
                row.getNString("LastName"),
                Role.fromDatabase(row.getNString("Role")));
    }
}
