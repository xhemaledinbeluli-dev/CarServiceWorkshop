package com.xhemaledinbeluli.model;

import java.math.BigDecimal;

/** One row of dbo.OrderServices: work done on an order, with the names of the service and the mechanic. */
public record OrderServiceLine(String serviceName, String mechanic, BigDecimal laborHours, BigDecimal price) {
}
