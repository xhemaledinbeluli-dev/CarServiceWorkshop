package com.xhemaledinbeluli.model;

import java.util.List;

/** One visit of a car to the workshop: the order with its work and its parts. */
public record Visit(ServiceOrderTotal order, List<OrderServiceLine> work, List<OrderPartLine> parts) {
}
