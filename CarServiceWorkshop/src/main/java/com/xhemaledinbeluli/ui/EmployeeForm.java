package com.xhemaledinbeluli.ui;

import com.xhemaledinbeluli.model.Role;
import com.xhemaledinbeluli.model.StaffMember;
import com.xhemaledinbeluli.service.EmployeeService;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.util.converter.LocalDateStringConverter;

import java.sql.SQLException;
import java.time.LocalDate;

/** Adds or changes an employee, and sets the password (FR-11). */
class EmployeeForm extends ManagerForm<StaffMember> {

    private final EmployeeService service;

    private final TextField firstName = new TextField();
    private final TextField lastName = new TextField();
    private final TextField email = new TextField();
    private final TextField phone = new TextField();
    private final DatePicker hireDate = new DatePicker();
    private final ComboBox<Role> role = new ComboBox<>();
    private final TextField specialization = new TextField();
    private final PasswordField password = new PasswordField();
    private final CheckBox active = new CheckBox("Active employee");

    private StaffMember member; // null: a new employee

    EmployeeForm(EmployeeService service) {
        this.service = service;
        email.setPromptText("name@example.com");
        hireDate.setConverter(new LocalDateStringConverter(Formats.DATE, Formats.DATE));
        hireDate.setEditable(false); // the date is picked in the calendar, so it is always a real date
        hireDate.setMaxWidth(Double.MAX_VALUE);
        role.getItems().setAll(Role.values());
        role.setPromptText("Choose");
        role.setMaxWidth(Double.MAX_VALUE);
        Forms.showPromptWhenEmpty(role);
        build(
                Forms.row(Forms.field("First name *", firstName), Forms.field("Last name *", lastName)),
                Forms.field("Email *", email),
                Forms.row(Forms.field("Phone", phone), Forms.field("Hire date *", hireDate)),
                Forms.row(Forms.field("Role *", role), Forms.field("Specialization", specialization)),
                Forms.field("Password", password),
                active);
    }

    @Override
    void open(StaffMember member) {
        this.member = member;
        boolean isNew = member == null;
        setTitle(isNew ? "New employee" : "Edit employee");
        firstName.setText(isNew ? "" : member.firstName());
        lastName.setText(isNew ? "" : member.lastName());
        email.setText(isNew ? "" : member.email());
        phone.setText(isNew ? "" : member.phone());
        hireDate.setValue(isNew ? LocalDate.now() : member.hireDate());
        role.setValue(isNew ? null : member.role());
        specialization.setText(isNew ? "" : member.specialization());
        password.clear();
        password.setPromptText(isNew ? "At least 8 characters" : "Empty keeps the old password");
        active.setSelected(isNew || member.active());
        Forms.show(active, !isNew);
        firstName.requestFocus();
    }

    @Override
    protected String save() throws SQLException {
        StaffMember typed = new StaffMember(
                member == null ? 0 : member.employeeId(),
                firstName.getText(),
                lastName.getText(),
                email.getText(),
                phone.getText(),
                role.getValue(),
                specialization.getText(),
                hireDate.getValue(),
                active.isSelected());
        service.save(typed, password.getText());
        return typed.fullName().strip() + " was saved.";
    }
}
