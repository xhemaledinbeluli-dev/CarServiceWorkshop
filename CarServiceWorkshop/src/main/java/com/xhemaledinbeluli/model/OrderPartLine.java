package com.xhemaledinbeluli.model;

import java.math.BigDecimal;

/** One row of dbo.OrderParts: a part used on an order. The unit price is the price on the day it was added. */
public record OrderPartLine(String partNumber, String name, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
}
