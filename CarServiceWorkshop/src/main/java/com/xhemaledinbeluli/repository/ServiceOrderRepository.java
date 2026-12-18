package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.ServiceOrderTotal;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Database access for service orders. The rules and the transactions are in the stored procedures. */
public class ServiceOrderRepository {

    /** Opens an order and returns its number. The procedure also updates the vehicle's mileage. */
    public int open(int vehicleId, int advisorId, int mileage, String complaint, LocalDate promisedDate)
            throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             CallableStatement call = connection.prepareCall("{call dbo.usp_ServiceOrder_Open(?, ?, ?, ?, ?, ?)}")) {
            call.setInt(1, vehicleId);
            call.setInt(2, advisorId);
            call.setInt(3, mileage);
            call.setNString(4, complaint);
            call.setObject(5, promisedDate);
            call.registerOutParameter(6, Types.INTEGER); // @NewServiceOrderId
            call.execute();
            return call.getInt(6);
        }
    }

    /** The orders of the cars that are still in the workshop. The earliest promised date comes first. */
    public List<ServiceOrderTotal> findActive() throws SQLException {
        String sql = """
                SELECT ServiceOrderId, [Status], OpenedAt, PromisedDate, PlateNumber, Vehicle, Customer, Phone,
                       LaborTotal, PartsTotal, Total, Paid, Balance
                FROM dbo.vw_ServiceOrderTotals
                WHERE [Status] IN (N'Open', N'InProgress', N'Completed')
                ORDER BY PromisedDate, ServiceOrderId
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            List<ServiceOrderTotal> orders = new ArrayList<>();
            while (row.next()) {
                orders.add(readOrder(row));
            }
            return orders;
        }
    }

    private ServiceOrderTotal readOrder(ResultSet row) throws SQLException {
        return new ServiceOrderTotal(
                row.getInt("ServiceOrderId"),
                row.getNString("Status"),
                row.getObject("OpenedAt", LocalDateTime.class),
                row.getObject("PromisedDate", LocalDate.class),
                row.getNString("PlateNumber"),
                row.getNString("Vehicle"),
                row.getNString("Customer"),
                row.getNString("Phone"),
                row.getBigDecimal("LaborTotal"),
                row.getBigDecimal("PartsTotal"),
                row.getBigDecimal("Total"),
                row.getBigDecimal("Paid"),
                row.getBigDecimal("Balance"));
    }
}
