package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.Vehicle;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Database access for vehicles. There are no stored procedures for vehicles, so this class
 * uses SQL with ? parameters: the driver sends the values apart from the SQL, which stops SQL injection.
 */
public class VehicleRepository {

    /** The columns every vehicle query returns, with the make, model and owner names. */
    private static final String SELECT_VEHICLE = """
            SELECT v.VehicleId, v.CustomerId, v.ModelId, md.MakeId, v.PlateNumber, v.VIN,
                   v.[Year], v.FuelType, v.Mileage,
                   mk.Name AS MakeName, md.Name AS ModelName,
                   c.FirstName + N' ' + c.LastName AS OwnerName
            FROM dbo.Vehicles AS v
            JOIN dbo.Models    AS md ON md.ModelId   = v.ModelId
            JOIN dbo.Makes     AS mk ON mk.MakeId    = md.MakeId
            JOIN dbo.Customers AS c  ON c.CustomerId = v.CustomerId
            """;

    /** Saves a new vehicle and returns the new id. */
    public int create(Vehicle vehicle) throws SQLException {
        String sql = """
                INSERT INTO dbo.Vehicles (CustomerId, ModelId, PlateNumber, VIN, [Year], FuelType, Mileage)
                OUTPUT INSERTED.VehicleId
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, vehicle.getCustomerId());
            query.setInt(2, vehicle.getModelId());
            query.setNString(3, vehicle.getPlateNumber());
            query.setString(4, vehicle.getVin());
            query.setInt(5, vehicle.getYear());
            query.setNString(6, vehicle.getFuelType());
            query.setInt(7, vehicle.getMileage());
            try (ResultSet row = query.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        }
    }

    /** Saves the changes. The mileage is left out: opening a service order updates it. */
    public void update(Vehicle vehicle) throws SQLException {
        String sql = """
                UPDATE dbo.Vehicles
                SET CustomerId = ?, ModelId = ?, PlateNumber = ?, VIN = ?, [Year] = ?, FuelType = ?
                WHERE VehicleId = ?
                """;
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, vehicle.getCustomerId());
            query.setInt(2, vehicle.getModelId());
            query.setNString(3, vehicle.getPlateNumber());
            query.setString(4, vehicle.getVin());
            query.setInt(5, vehicle.getYear());
            query.setNString(6, vehicle.getFuelType());
            query.setInt(7, vehicle.getVehicleId());
            query.executeUpdate();
        }
    }

    public void delete(int vehicleId) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement("DELETE FROM dbo.Vehicles WHERE VehicleId = ?")) {
            query.setInt(1, vehicleId);
            query.executeUpdate();
        }
    }

    /** The vehicle, or null if it does not exist. */
    public Vehicle findById(int vehicleId) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(SELECT_VEHICLE + " WHERE v.VehicleId = ?")) {
            query.setInt(1, vehicleId);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? readVehicle(row) : null;
            }
        }
    }

    /** The vehicle with exactly this plate, or null. Fast, because the plate has a unique index (NFR-04). */
    public Vehicle findByPlate(String plateNumber) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(SELECT_VEHICLE + " WHERE v.PlateNumber = ?")) {
            query.setNString(1, plateNumber);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? readVehicle(row) : null;
            }
        }
    }

    /** Vehicles whose plate, VIN, make and model, or owner contains the text. An empty text means all. */
    public List<Vehicle> search(String text) throws SQLException {
        String sql = SELECT_VEHICLE + """
                WHERE v.PlateNumber LIKE ? OR v.VIN LIKE ?
                   OR mk.Name + N' ' + md.Name LIKE ?
                   OR c.FirstName + N' ' + c.LastName LIKE ?
                ORDER BY v.PlateNumber
                """;
        String pattern = "%" + escapeLike(text == null ? "" : text) + "%";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++) {
                query.setNString(i, pattern);
            }
            List<Vehicle> vehicles = new ArrayList<>();
            try (ResultSet row = query.executeQuery()) {
                while (row.next()) {
                    vehicles.add(readVehicle(row));
                }
            }
            return vehicles;
        }
    }

    /** True if another vehicle (not the one with this id) already has this plate. */
    public boolean plateExists(String plateNumber, int exceptVehicleId) throws SQLException {
        return exists("SELECT 1 FROM dbo.Vehicles WHERE PlateNumber = ? AND VehicleId <> ?", plateNumber, exceptVehicleId);
    }

    /** True if another vehicle (not the one with this id) already has this VIN. */
    public boolean vinExists(String vin, int exceptVehicleId) throws SQLException {
        return exists("SELECT 1 FROM dbo.Vehicles WHERE VIN = ? AND VehicleId <> ?", vin, exceptVehicleId);
    }

    public boolean hasServiceOrders(int vehicleId) throws SQLException {
        String sql = "SELECT 1 FROM dbo.ServiceOrders WHERE VehicleId = ?";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, vehicleId);
            try (ResultSet row = query.executeQuery()) {
                return row.next();
            }
        }
    }

    /** Runs a query with a text and an id. True if it finds a row. */
    private boolean exists(String sql, String value, int id) throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setNString(1, value);
            query.setInt(2, id);
            try (ResultSet row = query.executeQuery()) {
                return row.next();
            }
        }
    }

    /** In LIKE, % _ and [ have a special meaning. Brackets make them normal characters. */
    private static String escapeLike(String text) {
        return text.replace("[", "[[]").replace("%", "[%]").replace("_", "[_]");
    }

    private Vehicle readVehicle(ResultSet row) throws SQLException {
        Vehicle vehicle = new Vehicle();
        vehicle.setVehicleId(row.getInt("VehicleId"));
        vehicle.setCustomerId(row.getInt("CustomerId"));
        vehicle.setMakeId(row.getInt("MakeId"));
        vehicle.setModelId(row.getInt("ModelId"));
        vehicle.setPlateNumber(row.getNString("PlateNumber"));
        vehicle.setVin(row.getString("VIN"));
        vehicle.setYear(row.getInt("Year"));
        vehicle.setFuelType(row.getNString("FuelType"));
        vehicle.setMileage(row.getInt("Mileage"));
        vehicle.setMakeName(row.getNString("MakeName"));
        vehicle.setModelName(row.getNString("ModelName"));
        vehicle.setOwnerName(row.getNString("OwnerName"));
        return vehicle;
    }
}
