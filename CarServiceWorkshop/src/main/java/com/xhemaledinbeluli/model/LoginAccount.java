package com.xhemaledinbeluli.model;

/** An employee with the saved password hash. Used only while logging in. */
public record LoginAccount(Employee employee, String passwordHash) {
}
