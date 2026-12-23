package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.MonthRevenue;
import com.xhemaledinbeluli.model.ServiceCount;
import com.xhemaledinbeluli.model.Statistics;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The numbers for the Statistics screen. SQL Server calculates all of them. */
public class StatisticsRepository {

    /** Still to pay: only completed orders, because the others are not finished yet. */
    public Statistics findKeyNumbers() throws SQLException {
        String sql = """
                SELECT (SELECT ISNULL(SUM(Amount), 0) FROM dbo.Payments
                        WHERE PaidAt >= DATEFROMPARTS(YEAR(GETDATE()), MONTH(GETDATE()), 1)) AS ReceivedThisMonth,
                       ISNULL(SUM(CASE WHEN [Status] = N'Completed' THEN Balance END), 0)    AS StillToPay,
                       ISNULL(CAST(AVG(CASE WHEN [Status] IN (N'Completed', N'Closed') THEN Total END)
                              AS DECIMAL(10,2)), 0)                                          AS AverageOrder,
                       COUNT(CASE WHEN [Status] IN (N'Open', N'InProgress', N'Completed') THEN 1 END) AS CarsInWorkshop
                FROM dbo.vw_ServiceOrderTotals
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            row.next(); // always exactly one row
            return new Statistics(
                    row.getBigDecimal("ReceivedThisMonth"),
                    row.getBigDecimal("StillToPay"),
                    row.getBigDecimal("AverageOrder"),
                    row.getInt("CarsInWorkshop"));
        }
    }

    /** The last 6 months. A month without payments is there too, with 0. */
    public List<MonthRevenue> findRevenuePerMonth() throws SQLException {
        String sql = """
                WITH Months AS
                (
                    SELECT DATEADD(MONTH, -Ago, DATEFROMPARTS(YEAR(GETDATE()), MONTH(GETDATE()), 1)) AS FirstDay
                    FROM (VALUES (0), (1), (2), (3), (4), (5)) AS n(Ago)
                )
                SELECT m.FirstDay, ISNULL(SUM(p.Amount), 0) AS Received
                FROM Months AS m
                LEFT JOIN dbo.Payments AS p
                       ON p.PaidAt >= m.FirstDay AND p.PaidAt < DATEADD(MONTH, 1, m.FirstDay)
                GROUP BY m.FirstDay
                ORDER BY m.FirstDay
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            List<MonthRevenue> months = new ArrayList<>();
            while (row.next()) {
                months.add(new MonthRevenue(row.getObject("FirstDay", LocalDate.class), row.getBigDecimal("Received")));
            }
            return months;
        }
    }

    /** The 5 services that were done most often, without cancelled orders. */
    public List<ServiceCount> findTopServices() throws SQLException {
        String sql = """
                SELECT TOP 5 st.Name, COUNT(*) AS Times
                FROM dbo.OrderServices AS os
                JOIN dbo.ServiceTypes  AS st ON st.ServiceTypeId  = os.ServiceTypeId
                JOIN dbo.ServiceOrders AS so ON so.ServiceOrderId = os.ServiceOrderId
                WHERE so.[Status] <> N'Cancelled'
                GROUP BY st.Name
                ORDER BY Times DESC, st.Name
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            List<ServiceCount> services = new ArrayList<>();
            while (row.next()) {
                services.add(new ServiceCount(row.getNString("Name"), row.getInt("Times")));
            }
            return services;
        }
    }
}
