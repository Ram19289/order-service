package com.order_service.event;

public final class KafkaTopics {

    public static final String CART_UPDATED = "cart-updated";
    public static final String ORDER_CREATED = "order-created";

    private KafkaTopics() {
    }
}
