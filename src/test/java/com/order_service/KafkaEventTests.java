package com.order_service;

import com.jayway.jsonpath.JsonPath;
import com.order_service.entity.Item;
import com.order_service.repository.ItemRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class KafkaEventTests extends KafkaMockedTest {

    @Autowired
    ItemRepository itemRepository;

    private Item item(String name) {
        return itemRepository.findByNameContainingIgnoreCase(name, PageRequest.of(0, 1)).getContent().get(0);
    }

    private String addBody(String userId, Long itemId, int quantity) {
        return "{\"userId\":\"" + userId + "\",\"itemId\":" + itemId + ",\"quantity\":" + quantity + "}";
    }

    @Test
    void addingToCartPublishesCartUpdated() throws Exception {
        Item airpods = item("AirPods");

        mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content(addBody("event-user-1", airpods.getId(), 2)))
                .andExpect(status().isCreated());

        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("cart-updated"), eq("event-user-1"), json.capture());

        String payload = json.getValue();
        assertEquals("event-user-1", JsonPath.read(payload, "$.userId"));
        assertEquals("ITEM_ADDED", JsonPath.read(payload, "$.action"));
        assertEquals("AirPods Pro", JsonPath.read(payload, "$.itemName"));
        assertEquals(2, (Integer) JsonPath.read(payload, "$.quantity"));
        assertEquals(1, (Integer) JsonPath.read(payload, "$.cartItemCount"));
        assertEquals(498.0, ((Number) JsonPath.read(payload, "$.cartTotal")).doubleValue());
        assertEquals(true, JsonPath.read(payload, "$.timestamp") != null);
    }

    @Test
    void removingFromCartPublishesCartUpdated() throws Exception {
        Item charger = item("USB-C");
        String added = mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content(addBody("event-user-2", charger.getId(), 1)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long cartItemId = ((Number) JsonPath.read(added, "$.items[0].id")).longValue();

        mockMvc.perform(delete("/api/cart/items/" + cartItemId)).andExpect(status().isNoContent());

        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate, org.mockito.Mockito.times(2)).send(eq("cart-updated"), eq("event-user-2"), json.capture());

        String removed = json.getAllValues().get(1);
        assertEquals("ITEM_REMOVED", JsonPath.read(removed, "$.action"));
        assertEquals(0, (Integer) JsonPath.read(removed, "$.cartItemCount"));
    }

    @Test
    void checkoutPublishesOrderCreatedWithOrderIdAsKey() throws Exception {
        Item monitor = item("27-inch");
        mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content(addBody("event-user-3", monitor.getId(), 1)))
                .andExpect(status().isCreated());

        String order = mockMvc.perform(post("/api/orders/checkout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"event-user-3\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String orderId = String.valueOf(((Number) JsonPath.read(order, "$.id")).longValue());

        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("order-created"), eq(orderId), json.capture());

        String payload = json.getValue();
        assertEquals("event-user-3", JsonPath.read(payload, "$.userId"));
        assertEquals("CREATED", JsonPath.read(payload, "$.status"));
        assertEquals(429.0, ((Number) JsonPath.read(payload, "$.total")).doubleValue());
        assertEquals("27-inch 4K Monitor", JsonPath.read(payload, "$.items[0].name"));
    }

    @Test
    void failedCheckoutPublishesNothing() throws Exception {
        mockMvc.perform(post("/api/orders/checkout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"event-user-empty\"}"))
                .andExpect(status().isConflict());

        verify(kafkaTemplate, never()).send(eq("order-created"), anyString(), anyString());
    }

    @Test
    void rejectedAddToCartPublishesNothing() throws Exception {
        Item monitor = item("27-inch");
        mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content(addBody("event-user-4", monitor.getId(), 99)))
                .andExpect(status().isConflict());

        verify(kafkaTemplate, never()).send(eq("cart-updated"), eq("event-user-4"), anyString());
    }
}
