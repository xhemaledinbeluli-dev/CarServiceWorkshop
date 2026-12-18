package com.xhemaledinbeluli.model;

/** One row of dbo.Employees. */
public record Employee(int employeeId, String firstName, String lastName) {

    @Override
    public String toString() {
        return firstName + " " + lastName; // what a ComboBox shows
    }
}
