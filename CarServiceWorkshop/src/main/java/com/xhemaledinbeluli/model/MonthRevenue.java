package com.xhemaledinbeluli.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** The money received in one month. The month is saved as its first day. */
public record MonthRevenue(LocalDate month, BigDecimal received) {
}
