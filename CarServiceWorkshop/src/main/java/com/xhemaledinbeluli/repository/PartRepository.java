package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.Part;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database access for the parts in stock. */
public class PartRepository {

    /** The view decides which parts are low and how many to order (FR-10). */
    private static final String SELECT_PART = """
            SELECT p.PartId, p.PartNumber, p.Name, p.UnitPrice, p.StockQuantity, p.ReorderLevel,
                   ISNULL(low.SuggestedOrderQty, 0) AS SuggestedOrder
            FROM dbo.Parts AS p
            LEFT JOIN dbo.vw_LowStockParts AS low ON low.PartId = p.PartId
            """;

    public List<Part> findAll(boolean lowStockOnly) throws SQLException {
        String sql = SELECT_PART + (lowStockOnly ? " WHERE low.PartId IS NOT NULL" : "") + " ORDER BY p.PartNumber";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            List<Part> parts = new ArrayList<>();
            while (row.next()) {
                parts.add(readPart(row));
            }
            return parts;
        }
    }

    /** The part with exactly this number, or null. */
    public Part findByNumber(String partNumber) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(SELECT_PART + " WHERE p.PartNumber = ?")) {
            query.setNString(1, partNumber);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? readPart(row) : null;
            }
        }
    }

    public void create(Part part) throws SQLException {
        String sql = """
                INSERT INTO dbo.Parts (PartNumber, Name, UnitPrice, ReorderLevel, StockQuantity)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement insert = connection.prepareStatement(sql)) {
            setValues(insert, part, part.stockQuantity());
            insert.executeUpdate();
        }
    }

    /**
     * Saves the changes and adds the received quantity to the stock.
     * SQL Server adds it to the stock of this moment, so a part used in the meantime is not lost.
     */
    public void update(Part part, int received) throws SQLException {
        String sql = """
                UPDATE dbo.Parts
                SET PartNumber = ?, Name = ?, UnitPrice = ?, ReorderLevel = ?, StockQuantity = StockQuantity + ?
                WHERE PartId = ?
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement update = connection.prepareStatement(sql)) {
            setValues(update, part, received);
            update.setInt(6, part.partId());
            update.executeUpdate();
        }
    }

    private static void setValues(PreparedStatement statement, Part part, int quantity) throws SQLException {
        statement.setNString(1, part.partNumber());
        statement.setNString(2, part.name());
        statement.setBigDecimal(3, part.unitPrice());
        statement.setInt(4, part.reorderLevel());
        statement.setInt(5, quantity);
    }

    private static Part readPart(ResultSet row) throws SQLException {
        return new Part(
                row.getInt("PartId"),
                row.getNString("PartNumber"),
                row.getNString("Name"),
                row.getBigDecimal("UnitPrice"),
                row.getInt("StockQuantity"),
                row.getInt("ReorderLevel"),
                row.getInt("SuggestedOrder"));
    }
}
