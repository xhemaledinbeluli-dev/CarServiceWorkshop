package com.xhemaledinbeluli.model;

import java.util.Locale;

/** What an employee may do. The same list as the CHECK constraint CK_Employees_Role. */
public enum Role {

    MANAGER("Manager"),
    ADVISOR("Advisor"),
    MECHANIC("Mechanic");

    private final String text;

    Role(String text) {
        this.text = text;
    }

    /** Turns the text of the column Role into a Role, for example "Advisor" into ADVISOR. */
    public static Role fromDatabase(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }

    @Override
    public String toString() {
        return text;
    }
}
