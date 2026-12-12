package com.order_service.config;

import com.order_service.event.KafkaTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    // Created on the broker at startup if they do not exist yet
    @Bean
    NewTopic cartUpdatedTopic() {
        return TopicBuilder.name(KafkaTopics.CART_UPDATED).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic orderCreatedTopic() {
        return TopicBuilder.name(KafkaTopics.ORDER_CREATED).partitions(1).replicas(1).build();
    }
}
