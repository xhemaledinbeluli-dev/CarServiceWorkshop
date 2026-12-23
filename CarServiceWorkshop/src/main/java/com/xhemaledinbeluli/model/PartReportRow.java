package com.xhemaledinbeluli.model;

import java.math.BigDecimal;

/** One row of the parts report. The running total adds up the revenue from the best part down. */
public record PartReportRow(int rank, String partNumber, String name, int unitsUsed,
                            BigDecimal revenue, BigDecimal sharePercent, BigDecimal runningTotal) {
}
