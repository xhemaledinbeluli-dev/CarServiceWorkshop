package com.xhemaledinbeluli.model;

import java.math.BigDecimal;

/** The four key numbers of the Statistics screen. */
public record Statistics(BigDecimal receivedThisMonth, BigDecimal stillToPay, BigDecimal averageOrder,
                         int carsInWorkshop) {
}
