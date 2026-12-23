package com.xhemaledinbeluli.model;

import java.time.LocalDate;

/** An employee with all the details that the manager can change. The password hash is never here. */
public record StaffMember(int employeeId, String firstName, String lastName, String email, String phone, Role role,
                          String specialization, LocalDate hireDate, boolean active) {

    public String fullName() {
        return firstName + " " + lastName;
    }
}
