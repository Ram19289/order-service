package com.order_service.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Published to the "order-created" topic (key = orderId) after checkout commits.
 * payment-service uses orderId and total to charge the order.
 */
public record OrderCreatedEvent(
        Long orderId,
        String userId,
        BigDecimal total,
        String status,
        List<Line> items,
        Instant timestamp) {

    public record Line(
            Long itemId,
            String name,
            BigDecimal price,
            Integer quantity) {
    }
}
