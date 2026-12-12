package com.order_service.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(String userId, List<Line> items, BigDecimal total) {

    public record Line(
            Long id,
            Long itemId,
            String name,
            BigDecimal price,
            Integer quantity,
            BigDecimal lineTotal) {
    }
}
