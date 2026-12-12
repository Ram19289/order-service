package com.order_service;

import com.order_service.entity.Item;
import com.order_service.repository.CartRepository;
import com.order_service.repository.ItemRepository;
import com.order_service.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderControllerTests extends KafkaMockedTest {

    @Autowired
    ItemRepository itemRepository;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    CartRepository cartRepository;

    private Item item(String name) {
        return itemRepository.findByNameContainingIgnoreCase(name, PageRequest.of(0, 1)).getContent().get(0);
    }

    private void addToCart(String userId, Long itemId, int quantity) throws Exception {
        mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"" + userId + "\",\"itemId\":" + itemId
                                + ",\"quantity\":" + quantity + "}"))
                .andExpect(status().isCreated());
    }

    private String checkoutBody(String userId) {
        return "{\"userId\":\"" + userId + "\"}";
    }

    @Test
    void checkoutCreatesOrderReducesStockAndEmptiesCart() throws Exception {
        Item watch = item("Smart Watch");
        int stockBefore = watch.getStock();
        addToCart("checkout-user", watch.getId(), 2);

        mockMvc.perform(post("/api/orders/checkout").contentType(MediaType.APPLICATION_JSON)
                        .content(checkoutBody("checkout-user")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.userId").value("checkout-user"))
                .andExpect(jsonPath("$.total").value(798.00))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].name").value("Smart Watch Series 9"))
                .andExpect(jsonPath("$.items[0].quantity").value(2));

        assertEquals(stockBefore - 2, itemRepository.findById(watch.getId()).orElseThrow().getStock());
        assertEquals(1, orderRepository.findByUserIdOrderByCreatedAtDesc("checkout-user").size());

        mockMvc.perform(get("/api/cart/checkout-user"))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void checkoutWithEmptyCartIsRejected() throws Exception {
        mockMvc.perform(post("/api/orders/checkout").contentType(MediaType.APPLICATION_JSON)
                        .content(checkoutBody("no-cart-user")))
                .andExpect(status().isConflict());
    }

    @Test
    void checkoutIsRejectedWhenStockDroppedAfterAddingToCart() throws Exception {
        Item keyboard = item("Mechanical Keyboard");
        addToCart("race-user", keyboard.getId(), 5);

        keyboard.setStock(3); // someone else bought most of the stock
        itemRepository.save(keyboard);

        mockMvc.perform(post("/api/orders/checkout").contentType(MediaType.APPLICATION_JSON)
                        .content(checkoutBody("race-user")))
                .andExpect(status().isConflict());

        // nothing changed: no order, cart still has its item
        assertEquals(0, orderRepository.findByUserIdOrderByCreatedAtDesc("race-user").size());
        mockMvc.perform(get("/api/cart/race-user"))
                .andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    void blankUserIdReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/orders/checkout").contentType(MediaType.APPLICATION_JSON)
                        .content(checkoutBody("")))
                .andExpect(status().isBadRequest());
    }
}
