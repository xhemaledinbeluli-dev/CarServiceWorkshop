package com.xhemaledinbeluli.ui;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** How dates, money and mileage look on every screen. */
final class Formats {

    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private Formats() {
    }

    /** For example "98.50 €". */
    static String money(BigDecimal amount) {
        return String.format(Locale.US, "%,.2f €", amount);
    }

    /** For example "103,400 km". */
    static String mileage(int km) {
        return String.format(Locale.US, "%,d km", km);
    }
}
