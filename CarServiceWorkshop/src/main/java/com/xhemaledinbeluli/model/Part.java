package com.xhemaledinbeluli.model;

import java.math.BigDecimal;

/** One row of dbo.Parts. */
public record Part(int partId, String partNumber, String name, BigDecimal unitPrice, int stockQuantity) {
}
