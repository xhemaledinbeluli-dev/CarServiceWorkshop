package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.Part;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Reads the parts in stock. */
public class PartRepository {

    /** The part with exactly this number, or null. */
    public Part findByNumber(String partNumber) throws SQLException {
        String sql = "SELECT PartId, PartNumber, Name, UnitPrice, StockQuantity FROM dbo.Parts WHERE PartNumber = ?";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setNString(1, partNumber);
            try (ResultSet row = query.executeQuery()) {
                if (!row.next()) {
                    return null;
                }
                return new Part(
                        row.getInt("PartId"),
                        row.getNString("PartNumber"),
                        row.getNString("Name"),
                        row.getBigDecimal("UnitPrice"),
                        row.getInt("StockQuantity"));
            }
        }
    }
}
