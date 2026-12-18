package com.xhemaledinbeluli.model;

/** One row of dbo.Models, for example Golf. Called VehicleModel so it is not confused with the model package. */
public record VehicleModel(int modelId, int makeId, String name) {

    @Override
    public String toString() {
        return name; // what a ComboBox shows
    }
}
