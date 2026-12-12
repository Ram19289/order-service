package com.order_service;

import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Base class for tests that call the API. KafkaTemplate is mocked, so tests
 * never write to a real broker, and we can verify what would be published.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class KafkaMockedTest {

    @Autowired
    protected MockMvc mockMvc;

    @MockitoBean
    protected KafkaTemplate<String, String> kafkaTemplate;

    @BeforeEach
    void stubKafka() {
        Mockito.reset(kafkaTemplate);
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));
    }
}
