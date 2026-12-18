package com.xhemaledinbeluli.model;

import java.util.List;

/** One row of dbo.Vehicles, with the names the screen shows next to it. */
public class Vehicle {

    /** The same list as the CHECK constraint CK_Vehicles_FuelType. */
    public static final List<String> FUEL_TYPES = List.of("Petrol", "Diesel", "Hybrid", "Electric", "LPG");

    private int vehicleId;
    private int customerId;
    private int makeId;
    private int modelId;
    private String plateNumber;
    private String vin;
    private int year;
    private String fuelType;
    private int mileage;

    // read from the joined tables, only for showing
    private String makeName;
    private String modelName;
    private String ownerName;

    public int getVehicleId() { return vehicleId; }
    public void setVehicleId(int vehicleId) { this.vehicleId = vehicleId; }

    public int getCustomerId() { return customerId; }
    public void setCustomerId(int customerId) { this.customerId = customerId; }

    public int getMakeId() { return makeId; }
    public void setMakeId(int makeId) { this.makeId = makeId; }

    public int getModelId() { return modelId; }
    public void setModelId(int modelId) { this.modelId = modelId; }

    public String getPlateNumber() { return plateNumber; }
    public void setPlateNumber(String plateNumber) { this.plateNumber = plateNumber; }

    public String getVin() { return vin; }
    public void setVin(String vin) { this.vin = vin; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public String getFuelType() { return fuelType; }
    public void setFuelType(String fuelType) { this.fuelType = fuelType; }

    public int getMileage() { return mileage; }
    public void setMileage(int mileage) { this.mileage = mileage; }

    public String getMakeName() { return makeName; }
    public void setMakeName(String makeName) { this.makeName = makeName; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    /** For example "Volkswagen Golf". */
    public String getMakeAndModel() { return makeName + " " + modelName; }
}
