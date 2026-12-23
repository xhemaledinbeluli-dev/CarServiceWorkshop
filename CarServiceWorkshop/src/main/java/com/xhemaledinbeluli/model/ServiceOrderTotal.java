package com.xhemaledinbeluli.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * An order with its car, its customer and its totals (the view dbo.vw_ServiceOrderTotals).
 * The days late are 0 if the order is not late.
 */
public record ServiceOrderTotal(
        int serviceOrderId,
        String status,
        LocalDateTime openedAt,
        LocalDate promisedDate,
        int daysLate,
        String plateNumber,
        String vehicle,
        String customer,
        String phone,
        int mileageIn,
        String complaint,
        BigDecimal laborTotal,
        BigDecimal partsTotal,
        BigDecimal total,
        BigDecimal paid,
        BigDecimal balance) {
}
