package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.LoginAccount;
import com.xhemaledinbeluli.repository.EmployeeRepository;

import java.sql.SQLException;

/** Logging in and out, and setting passwords (NFR-03). */
public class LoginService {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 100;

    private final EmployeeRepository employees;

    public LoginService(EmployeeRepository employees) {
        this.employees = employees;
    }

    /** The same message for a wrong email and a wrong password, so nobody learns which emails exist. */
    public void logIn(String email, String password) throws SQLException {
        String cleanEmail = Validation.required(email, "Email", 255);
        checkNotEmpty(password);
        LoginAccount account = employees.findForLogin(cleanEmail);
        if (account == null || !PasswordHasher.matches(password, account.passwordHash())) {
            throw new IllegalArgumentException("Wrong email or password.");
        }
        CurrentUser.set(account.employee());
    }

    public void logOut() {
        CurrentUser.set(null);
    }

    /** Saves only the hash. The password itself is never saved. */
    public void setPassword(String email, String password) throws SQLException {
        String cleanEmail = Validation.required(email, "Email", 255);
        checkNewPassword(password);
        if (!employees.updatePasswordHash(cleanEmail, PasswordHasher.hash(password))) {
            throw new IllegalArgumentException("No active employee has this email.");
        }
    }

    static void checkNewPassword(String password) {
        checkNotEmpty(password);
        if (password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must have " + MIN_PASSWORD_LENGTH
                    + " to " + MAX_PASSWORD_LENGTH + " characters.");
        }
    }

    private static void checkNotEmpty(String password) {
        if (password == null || password.isEmpty()) { // spaces are allowed in a password
            throw new IllegalArgumentException("Password is required.");
        }
    }
}
