package com.xhemaledinbeluli;

import com.xhemaledinbeluli.repository.EmployeeRepository;
import com.xhemaledinbeluli.service.LoginService;

import java.io.Console;
import java.sql.SQLException;

/**
 * A small console program that sets the password of an employee.
 * Run it once for each employee after 02_seed.sql, because the sample data has no real passwords.
 */
public class SetPassword {

    public static void main(String[] args) {
        LoginService service = new LoginService(new EmployeeRepository());
        System.out.println("Set the passwords of the employees. Leave the email empty to stop.");
        while (true) {
            String email = IO.readln("Email: ");
            if (email == null || email.isBlank()) {
                return;
            }
            try {
                service.setPassword(email, readPassword());
                System.out.println("The password was saved.");
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            } catch (SQLException | IllegalStateException e) {
                System.out.println("The database did not answer correctly: " + e.getMessage());
                return;
            }
        }
    }

    /** In a terminal the password stays hidden. The Run window of IntelliJ has no console, so there it is visible. */
    private static String readPassword() {
        Console console = System.console();
        if (console == null) {
            return IO.readln("Password (visible while you type): ");
        }
        char[] password = console.readPassword("Password: ");
        return password == null ? null : new String(password);
    }
}
