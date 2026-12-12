package com.order_service.dto;

import com.order_service.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String userId,
        OrderStatus status,
        BigDecimal total,
        Instant createdAt,
        List<Line> items) {

    public record Line(
            Long itemId,
            String name,
            BigDecimal price,
            Integer quantity,
            BigDecimal lineTotal) {
    }
}
