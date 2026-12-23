package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.Make;
import com.xhemaledinbeluli.model.Vehicle;
import com.xhemaledinbeluli.model.VehicleModel;
import com.xhemaledinbeluli.repository.MakeRepository;
import com.xhemaledinbeluli.repository.VehicleRepository;

import java.sql.SQLException;
import java.time.Year;
import java.util.List;
import java.util.Locale;

/** Checks the input for vehicles, then calls the repositories (FR-03). */
public class VehicleService {

    private static final int FIRST_YEAR = 1980; // the same limits as CK_Vehicles_Year
    private static final int MAX_MILEAGE = 2_000_000;

    private final VehicleRepository vehicles;
    private final MakeRepository makes;

    public VehicleService(VehicleRepository vehicles, MakeRepository makes) {
        this.vehicles = vehicles;
        this.makes = makes;
    }

    /** Saves a new vehicle (id 0) or the changes to an existing one. */
    public void save(Vehicle vehicle) throws SQLException {
        CurrentUser.checkCanServeCustomers();
        check(vehicle);
        // the table also refuses duplicates, but this gives the user a clear message
        if (vehicles.plateExists(vehicle.getPlateNumber(), vehicle.getVehicleId())) {
            throw new IllegalArgumentException("A vehicle with the plate " + vehicle.getPlateNumber() + " already exists.");
        }
        if (vehicles.vinExists(vehicle.getVin(), vehicle.getVehicleId())) {
            throw new IllegalArgumentException("A vehicle with this VIN already exists.");
        }
        if (vehicle.getVehicleId() == 0) {
            vehicle.setVehicleId(vehicles.create(vehicle));
        } else {
            vehicles.update(vehicle);
        }
    }

    /** A vehicle with service orders is part of the history, so it is never deleted. */
    public void delete(Vehicle vehicle) throws SQLException {
        CurrentUser.checkCanServeCustomers();
        if (vehicles.hasServiceOrders(vehicle.getVehicleId())) {
            throw new IllegalStateException("The vehicle " + vehicle.getPlateNumber()
                    + " has service orders, so it cannot be deleted. Its history must be kept.");
        }
        vehicles.delete(vehicle.getVehicleId());
    }

    public Vehicle findById(int vehicleId) throws SQLException {
        Vehicle vehicle = vehicles.findById(vehicleId);
        if (vehicle == null) {
            throw new IllegalStateException("This vehicle no longer exists.");
        }
        return vehicle;
    }

    public Vehicle findByPlate(String plateNumber) throws SQLException {
        String plate = Validation.required(plateNumber, "Plate number", 15).toUpperCase(Locale.ROOT);
        Vehicle vehicle = vehicles.findByPlate(plate);
        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle not found.");
        }
        return vehicle;
    }

    public List<Vehicle> search(String text) throws SQLException {
        return vehicles.search(Validation.optional(text, "Search text", 100));
    }

    public List<Make> findAllMakes() throws SQLException {
        return makes.findAllMakes();
    }

    public List<VehicleModel> findModels(int makeId) throws SQLException {
        return makes.findModels(makeId);
    }

    /** Cleans the fields and checks the same rules as the table dbo.Vehicles. */
    private void check(Vehicle vehicle) {
        if (vehicle.getCustomerId() == 0) {
            throw new IllegalArgumentException("Choose the owner.");
        }
        if (vehicle.getModelId() == 0) {
            throw new IllegalArgumentException("Choose the make and the model.");
        }

        String plate = Validation.required(vehicle.getPlateNumber(), "Plate number", 15).toUpperCase(Locale.ROOT);
        if (!plate.matches("[A-Z0-9 -]{4,15}")) {
            throw new IllegalArgumentException(
                    "Plate number must have 4 to 15 characters: only letters, digits, spaces and -.");
        }
        vehicle.setPlateNumber(plate);

        String vin = Validation.required(vehicle.getVin(), "VIN", 17).toUpperCase(Locale.ROOT);
        if (!vin.matches("[A-HJ-NPR-Z0-9]{17}")) {
            throw new IllegalArgumentException(
                    "VIN must have exactly 17 letters and digits, and never the letters I, O or Q.");
        }
        vehicle.setVin(vin);

        int lastYear = Year.now().getValue() + 1;
        if (vehicle.getYear() < FIRST_YEAR || vehicle.getYear() > lastYear) {
            throw new IllegalArgumentException("Year must be between " + FIRST_YEAR + " and " + lastYear + ".");
        }
        // check null first: List.of(...).contains(null) throws an exception instead of returning false
        if (vehicle.getFuelType() == null || !Vehicle.FUEL_TYPES.contains(vehicle.getFuelType())) {
            throw new IllegalArgumentException("Choose the fuel type.");
        }
        if (vehicle.getMileage() < 0 || vehicle.getMileage() > MAX_MILEAGE) {
            throw new IllegalArgumentException("Mileage must be between 0 and " + MAX_MILEAGE + " km.");
        }
    }
}
