package com.order_service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

/**
 * Sends domain events to Kafka only after the database transaction commits,
 * so a rolled-back checkout never produces an event. A Kafka failure is logged
 * and never fails the HTTP request.
 */
@Component
public class KafkaEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;

    public KafkaEventPublisher(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(CartUpdatedEvent event) {
        send(KafkaTopics.CART_UPDATED, event.userId(), event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(OrderCreatedEvent event) {
        send(KafkaTopics.ORDER_CREATED, String.valueOf(event.orderId()), event);
    }

    private void send(String topic, String key, Object event) {
        try {
            String json = jsonMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, key, json).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("Failed to publish to {} (key={})", topic, key, error);
                }
            });
        } catch (Exception e) {
            log.error("Failed to publish to {} (key={})", topic, key, e);
        }
    }
}
