package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.ServiceType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Reads the catalogue of services. */
public class ServiceTypeRepository {

    /** The services the workshop still offers. */
    public List<ServiceType> findActive() throws SQLException {
        String sql = """
                SELECT ServiceTypeId, Name, StandardPrice, StandardHours
                FROM dbo.ServiceTypes
                WHERE IsActive = 1
                ORDER BY Name
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            List<ServiceType> types = new ArrayList<>();
            while (row.next()) {
                types.add(new ServiceType(
                        row.getInt("ServiceTypeId"),
                        row.getNString("Name"),
                        row.getBigDecimal("StandardPrice"),
                        row.getBigDecimal("StandardHours")));
            }
            return types;
        }
    }
}
