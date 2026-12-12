package com.order_service.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published to the "cart-updated" topic (key = userId) whenever a cart changes.
 * notification-service uses the timestamp to find abandoned carts.
 */
public record CartUpdatedEvent(
        String userId,
        Action action,
        Long itemId,
        String itemName,
        Integer quantity,
        Integer cartItemCount,
        BigDecimal cartTotal,
        Instant timestamp) {

    public enum Action {
        ITEM_ADDED, ITEM_REMOVED
    }
}
