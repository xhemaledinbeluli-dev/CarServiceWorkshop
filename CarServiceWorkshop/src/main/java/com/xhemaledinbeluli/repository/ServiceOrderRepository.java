package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.OrderPartLine;
import com.xhemaledinbeluli.model.OrderServiceLine;
import com.xhemaledinbeluli.model.ServiceOrderTotal;
import com.xhemaledinbeluli.model.Visit;

import java.math.BigDecimal;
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

    /** Late: the car is not finished and the promised date has passed (the same rule as report R5). */
    private static final String IS_LATE =
            "t.[Status] IN (N'Open', N'InProgress') AND t.PromisedDate < CAST(GETDATE() AS DATE)";

    /** The view has the totals. The mileage and the complaint come from the table itself. */
    private static final String SELECT_ORDER = """
            SELECT t.ServiceOrderId, t.[Status], t.OpenedAt, t.PromisedDate, t.PlateNumber, t.Vehicle,
                   t.Customer, t.Phone, so.MileageIn, so.Complaint,
                   t.LaborTotal, t.PartsTotal, t.Total, t.Paid, t.Balance,
                   CASE WHEN %s THEN DATEDIFF(DAY, t.PromisedDate, GETDATE()) ELSE 0 END AS DaysLate
            FROM dbo.vw_ServiceOrderTotals AS t
            JOIN dbo.ServiceOrders AS so ON so.ServiceOrderId = t.ServiceOrderId
            """.formatted(IS_LATE);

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
        return findOrders("""
                WHERE t.[Status] IN (N'Open', N'InProgress', N'Completed')
                ORDER BY t.PromisedDate, t.ServiceOrderId
                """);
    }

    /** The late orders (FR-08). The longest wait comes first. */
    public List<ServiceOrderTotal> findLate() throws SQLException {
        return findOrders("WHERE " + IS_LATE + " ORDER BY t.PromisedDate, t.ServiceOrderId");
    }

    private List<ServiceOrderTotal> findOrders(String whereAndOrder) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(SELECT_ORDER + whereAndOrder);
             ResultSet row = query.executeQuery()) {
            List<ServiceOrderTotal> orders = new ArrayList<>();
            while (row.next()) {
                orders.add(readOrder(row));
            }
            return orders;
        }
    }

    /**
     * Every visit of a vehicle, also the cancelled ones (FR-09). The newest comes first.
     * All the queries share one connection, because opening a connection is much slower than a query.
     */
    public List<Visit> findHistory(int vehicleId) throws SQLException {
        String sql = SELECT_ORDER + " WHERE t.VehicleId = ? ORDER BY t.OpenedAt DESC, t.ServiceOrderId DESC";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, vehicleId);
            List<ServiceOrderTotal> orders = new ArrayList<>();
            try (ResultSet row = query.executeQuery()) {
                while (row.next()) {
                    orders.add(readOrder(row));
                }
            }
            List<Visit> visits = new ArrayList<>();
            for (ServiceOrderTotal order : orders) {
                visits.add(new Visit(order,
                        findServices(connection, order.serviceOrderId()),
                        findParts(connection, order.serviceOrderId())));
            }
            return visits;
        }
    }

    /** The order, or null if it does not exist. */
    public ServiceOrderTotal findById(int serviceOrderId) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(SELECT_ORDER + " WHERE t.ServiceOrderId = ?")) {
            query.setInt(1, serviceOrderId);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? readOrder(row) : null;
            }
        }
    }

    /** The work on an order. */
    public List<OrderServiceLine> findServices(int serviceOrderId) throws SQLException {
        try (Connection connection = DbConnection.getConnection()) {
            return findServices(connection, serviceOrderId);
        }
    }

    private List<OrderServiceLine> findServices(Connection connection, int serviceOrderId) throws SQLException {
        String sql = """
                SELECT st.Name, e.FirstName + N' ' + e.LastName AS Mechanic, os.LaborHours, os.Price
                FROM dbo.OrderServices AS os
                JOIN dbo.ServiceTypes AS st ON st.ServiceTypeId = os.ServiceTypeId
                JOIN dbo.Employees    AS e  ON e.EmployeeId     = os.MechanicId
                WHERE os.ServiceOrderId = ?
                ORDER BY st.Name
                """;
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, serviceOrderId);
            try (ResultSet row = query.executeQuery()) {
                List<OrderServiceLine> lines = new ArrayList<>();
                while (row.next()) {
                    lines.add(new OrderServiceLine(
                            row.getNString("Name"),
                            row.getNString("Mechanic"),
                            row.getBigDecimal("LaborHours"),
                            row.getBigDecimal("Price")));
                }
                return lines;
            }
        }
    }

    /** The parts used on an order. */
    public List<OrderPartLine> findParts(int serviceOrderId) throws SQLException {
        try (Connection connection = DbConnection.getConnection()) {
            return findParts(connection, serviceOrderId);
        }
    }

    private List<OrderPartLine> findParts(Connection connection, int serviceOrderId) throws SQLException {
        String sql = """
                SELECT p.PartNumber, p.Name, op.Quantity, op.UnitPrice, op.Quantity * op.UnitPrice AS LineTotal
                FROM dbo.OrderParts AS op
                JOIN dbo.Parts      AS p ON p.PartId = op.PartId
                WHERE op.ServiceOrderId = ?
                ORDER BY p.PartNumber
                """;
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, serviceOrderId);
            try (ResultSet row = query.executeQuery()) {
                List<OrderPartLine> lines = new ArrayList<>();
                while (row.next()) {
                    lines.add(new OrderPartLine(
                            row.getNString("PartNumber"),
                            row.getNString("Name"),
                            row.getInt("Quantity"),
                            row.getBigDecimal("UnitPrice"),
                            row.getBigDecimal("LineTotal")));
                }
                return lines;
            }
        }
    }

    /** Adds work to an order. A null price means the catalogue price. */
    public void addService(int serviceOrderId, int serviceTypeId, int mechanicId, BigDecimal hours, BigDecimal price)
            throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             CallableStatement call = connection.prepareCall("{call dbo.usp_ServiceOrder_AddService(?, ?, ?, ?, ?)}")) {
            call.setInt(1, serviceOrderId);
            call.setInt(2, serviceTypeId);
            call.setInt(3, mechanicId);
            call.setBigDecimal(4, hours);
            call.setBigDecimal(5, price);
            call.execute();
        }
    }

    /** Adds a part to an order and lowers the stock. Returns how many are left in stock. */
    public int addPart(int serviceOrderId, int partId, int quantity) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             CallableStatement call = connection.prepareCall("{call dbo.usp_ServiceOrder_AddPart(?, ?, ?)}")) {
            call.setInt(1, serviceOrderId);
            call.setInt(2, partId);
            call.setInt(3, quantity);
            try (ResultSet row = call.executeQuery()) {
                row.next();
                return row.getInt("StockLeft");
            }
        }
    }

    /** Marks the work as finished. The procedure closes a free order at once, because there is nothing to pay. */
    public void complete(int serviceOrderId) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             CallableStatement call = connection.prepareCall("{call dbo.usp_ServiceOrder_Complete(?)}")) {
            call.setInt(1, serviceOrderId);
            call.execute();
        }
    }

    private ServiceOrderTotal readOrder(ResultSet row) throws SQLException {
        return new ServiceOrderTotal(
                row.getInt("ServiceOrderId"),
                row.getNString("Status"),
                row.getObject("OpenedAt", LocalDateTime.class),
                row.getObject("PromisedDate", LocalDate.class),
                row.getInt("DaysLate"),
                row.getNString("PlateNumber"),
                row.getNString("Vehicle"),
                row.getNString("Customer"),
                row.getNString("Phone"),
                row.getInt("MileageIn"),
                row.getNString("Complaint"),
                row.getBigDecimal("LaborTotal"),
                row.getBigDecimal("PartsTotal"),
                row.getBigDecimal("Total"),
                row.getBigDecimal("Paid"),
                row.getBigDecimal("Balance"));
    }
}
