package com.xhemaledinbeluli.model;

import java.math.BigDecimal;

/** One row of dbo.Parts. The suggested order comes from the view vw_LowStockParts; it is 0 if there is enough stock. */
public record Part(int partId, String partNumber, String name, BigDecimal unitPrice,
                   int stockQuantity, int reorderLevel, int suggestedOrder) {
}
