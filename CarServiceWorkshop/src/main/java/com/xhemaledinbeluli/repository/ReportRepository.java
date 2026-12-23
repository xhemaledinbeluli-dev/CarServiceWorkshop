package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.MechanicReportRow;
import com.xhemaledinbeluli.model.PartReportRow;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** The reports. SQL Server calculates every number; the queries are R2 and R4 from 03_logic.sql. */
public class ReportRepository {

    /** Every mechanic with work, not only those with 2 hours or more as in R2. */
    public List<MechanicReportRow> findMechanicWork() throws SQLException {
        String sql = """
                SELECT e.FirstName + N' ' + e.LastName AS Mechanic, e.Specialization,
                       COUNT(*) AS Jobs, SUM(os.LaborHours) AS Hours, SUM(os.Price) AS LaborBilled
                FROM dbo.OrderServices AS os
                JOIN dbo.Employees     AS e  ON e.EmployeeId      = os.MechanicId
                JOIN dbo.ServiceOrders AS so ON so.ServiceOrderId = os.ServiceOrderId
                WHERE so.[Status] <> N'Cancelled'
                GROUP BY e.EmployeeId, e.FirstName, e.LastName, e.Specialization
                ORDER BY Hours DESC, Mechanic
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            List<MechanicReportRow> rows = new ArrayList<>();
            while (row.next()) {
                rows.add(new MechanicReportRow(
                        row.getNString("Mechanic"),
                        row.getNString("Specialization"),
                        row.getInt("Jobs"),
                        row.getBigDecimal("Hours"),
                        row.getBigDecimal("LaborBilled")));
            }
            return rows;
        }
    }

    /** Every part that was used, the one with the most revenue first. */
    public List<PartReportRow> findPartRevenue() throws SQLException {
        String sql = """
                WITH PartRevenue AS
                (
                    SELECT p.PartNumber, p.Name,
                           SUM(op.Quantity)                AS UnitsUsed,
                           SUM(op.Quantity * op.UnitPrice) AS Revenue
                    FROM dbo.OrderParts    AS op
                    JOIN dbo.Parts         AS p  ON p.PartId          = op.PartId
                    JOIN dbo.ServiceOrders AS so ON so.ServiceOrderId = op.ServiceOrderId
                    WHERE so.[Status] <> N'Cancelled'
                    GROUP BY p.PartNumber, p.Name
                )
                SELECT RANK() OVER (ORDER BY Revenue DESC) AS [Rank],
                       PartNumber, Name, UnitsUsed, Revenue,
                       CAST(100.0 * Revenue / NULLIF(SUM(Revenue) OVER (), 0) AS DECIMAL(5,1)) AS SharePercent,
                       SUM(Revenue) OVER (ORDER BY Revenue DESC, PartNumber
                                          ROWS UNBOUNDED PRECEDING) AS RunningTotal
                FROM PartRevenue
                ORDER BY [Rank], PartNumber
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            List<PartReportRow> rows = new ArrayList<>();
            while (row.next()) {
                rows.add(new PartReportRow(
                        row.getInt("Rank"),
                        row.getNString("PartNumber"),
                        row.getNString("Name"),
                        row.getInt("UnitsUsed"),
                        row.getBigDecimal("Revenue"),
                        row.getBigDecimal("SharePercent"),
                        row.getBigDecimal("RunningTotal")));
            }
            return rows;
        }
    }
}
