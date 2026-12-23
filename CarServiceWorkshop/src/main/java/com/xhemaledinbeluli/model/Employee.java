package com.xhemaledinbeluli.model;

/** One row of dbo.Employees. The password hash is not here, so no screen ever holds it. */
public record Employee(int employeeId, String firstName, String lastName, Role role) {

    @Override
    public String toString() {
        return firstName + " " + lastName; // what a ComboBox shows
    }
}
