package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.ServiceType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database access for the catalogue of services. */
public class ServiceTypeRepository {

    /** The services the workshop still offers. */
    public List<ServiceType> findActive() throws SQLException {
        return findAll(false);
    }

    public List<ServiceType> findAll(boolean includeInactive) throws SQLException {
        String sql = """
                SELECT ServiceTypeId, Name, StandardPrice, StandardHours, IsActive
                FROM dbo.ServiceTypes
                WHERE IsActive = 1 OR ? = 1
                ORDER BY Name
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setBoolean(1, includeInactive);
            try (ResultSet row = query.executeQuery()) {
                List<ServiceType> types = new ArrayList<>();
                while (row.next()) {
                    types.add(new ServiceType(
                            row.getInt("ServiceTypeId"),
                            row.getNString("Name"),
                            row.getBigDecimal("StandardPrice"),
                            row.getBigDecimal("StandardHours"),
                            row.getBoolean("IsActive")));
                }
                return types;
            }
        }
    }

    /** True if another service already has this name. */
    public boolean nameExists(String name, int exceptId) throws SQLException {
        String sql = "SELECT 1 FROM dbo.ServiceTypes WHERE Name = ? AND ServiceTypeId <> ?";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setNString(1, name);
            query.setInt(2, exceptId);
            try (ResultSet row = query.executeQuery()) {
                return row.next();
            }
        }
    }

    public void create(ServiceType type) throws SQLException {
        String sql = "INSERT INTO dbo.ServiceTypes (Name, StandardPrice, StandardHours, IsActive) VALUES (?, ?, ?, ?)";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement insert = connection.prepareStatement(sql)) {
            setValues(insert, type);
            insert.executeUpdate();
        }
    }

    public void update(ServiceType type) throws SQLException {
        String sql = """
                UPDATE dbo.ServiceTypes SET Name = ?, StandardPrice = ?, StandardHours = ?, IsActive = ?
                WHERE ServiceTypeId = ?
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement update = connection.prepareStatement(sql)) {
            setValues(update, type);
            update.setInt(5, type.serviceTypeId());
            update.executeUpdate();
        }
    }

    private static void setValues(PreparedStatement statement, ServiceType type) throws SQLException {
        statement.setNString(1, type.name());
        statement.setBigDecimal(2, type.standardPrice());
        statement.setBigDecimal(3, type.standardHours());
        statement.setBoolean(4, type.active());
    }
}
