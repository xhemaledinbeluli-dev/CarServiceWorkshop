package com.xhemaledinbeluli.model;

import java.math.BigDecimal;

/** One row of the mechanics report: how much a mechanic worked and how much was billed for it. */
public record MechanicReportRow(String mechanic, String specialization, int jobs,
                                BigDecimal hours, BigDecimal laborBilled) {
}
