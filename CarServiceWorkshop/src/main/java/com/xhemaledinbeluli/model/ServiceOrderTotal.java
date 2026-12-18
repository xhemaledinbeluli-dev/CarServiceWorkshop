package com.xhemaledinbeluli.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** One row of the view dbo.vw_ServiceOrderTotals: an order with its car, its customer and its totals. */
public record ServiceOrderTotal(
        int serviceOrderId,
        String status,
        LocalDateTime openedAt,
        LocalDate promisedDate,
        String plateNumber,
        String vehicle,
        String customer,
        String phone,
        BigDecimal laborTotal,
        BigDecimal partsTotal,
        BigDecimal total,
        BigDecimal paid,
        BigDecimal balance) {
}
