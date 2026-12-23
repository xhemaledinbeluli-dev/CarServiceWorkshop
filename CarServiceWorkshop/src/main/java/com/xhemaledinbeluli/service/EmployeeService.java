package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.StaffMember;
import com.xhemaledinbeluli.repository.EmployeeRepository;

import java.sql.SQLException;
import java.util.List;

/** The employees (FR-11). Only for the manager. An employee is never deleted, because old orders point to them. */
public class EmployeeService {

    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    public List<StaffMember> findAll(boolean includeInactive) throws SQLException {
        return repository.findStaff(includeInactive);
    }

    /** Saves a new employee (id 0) or the changes to an existing one. An empty password keeps the old one. */
    public void save(StaffMember member, String password) throws SQLException {
        CurrentUser.checkIsManager();
        StaffMember clean = check(member);
        boolean isNew = member.employeeId() == 0;
        boolean noPassword = password == null || password.isEmpty();
        if (isNew || !noPassword) {
            LoginService.checkNewPassword(password);
        }
        if (repository.emailExists(clean.email(), clean.employeeId())) {
            throw new IllegalArgumentException("An employee with this email already exists.");
        }

        if (isNew) {
            repository.create(clean, PasswordHasher.hash(password));
        } else {
            repository.update(clean, noPassword ? null : PasswordHasher.hash(password));
        }
    }

    private static StaffMember check(StaffMember member) {
        String firstName = Validation.required(member.firstName(), "First name", 50);
        String lastName = Validation.required(member.lastName(), "Last name", 50);
        String email = Validation.required(member.email(), "Email", 255);
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Email must look like name@example.com.");
        }
        String phone = Validation.optional(member.phone(), "Phone", 20);
        if (phone != null && !phone.matches("[0-9+ ]{8,}")) {
            throw new IllegalArgumentException("Phone must have at least 8 characters: only digits, spaces and +.");
        }
        if (member.role() == null) {
            throw new IllegalArgumentException("Choose the role.");
        }
        if (member.hireDate() == null) {
            throw new IllegalArgumentException("Choose the hire date.");
        }
        // so there is always at least one manager who can log in
        if (member.employeeId() == CurrentUser.get().employeeId()
                && (!member.active() || member.role() != CurrentUser.get().role())) {
            throw new IllegalStateException("You cannot change your own role or make yourself inactive.");
        }
        return new StaffMember(member.employeeId(), firstName, lastName, email, phone, member.role(),
                Validation.optional(member.specialization(), "Specialization", 50), member.hireDate(), member.active());
    }
}
