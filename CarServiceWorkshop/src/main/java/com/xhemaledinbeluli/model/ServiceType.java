package com.xhemaledinbeluli.model;

import java.math.BigDecimal;

/** One row of dbo.ServiceTypes: a service from the catalogue, with its usual price and hours. */
public record ServiceType(int serviceTypeId, String name, BigDecimal standardPrice, BigDecimal standardHours,
                          boolean active) {

    @Override
    public String toString() {
        return name; // what a ComboBox shows
    }
}
