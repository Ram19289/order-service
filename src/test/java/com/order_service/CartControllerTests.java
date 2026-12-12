package com.order_service;

import com.order_service.repository.ItemRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CartControllerTests extends KafkaMockedTest {

    @Autowired
    ItemRepository itemRepository;

    private Long itemId(String name) {
        return itemRepository.findByNameContainingIgnoreCase(name,
                org.springframework.data.domain.PageRequest.of(0, 1)).getContent().get(0).getId();
    }

    private String body(String userId, Long itemId, int quantity) {
        return "{\"userId\":\"" + userId + "\",\"itemId\":" + itemId + ",\"quantity\":" + quantity + "}";
    }

    @Test
    void emptyCartForUnknownUser() throws Exception {
        mockMvc.perform(get("/api/cart/nobody"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void addingSameItemTwiceMergesQuantityAndComputesTotal() throws Exception {
        Long mouse = itemId("Logitech");
        mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content(body("merge-user", mouse, 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(1));
        mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content(body("merge-user", mouse, 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.total").value(299.97));

        mockMvc.perform(get("/api/cart/merge-user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Logitech MX Master 3 Mouse"));
    }

    @Test
    void quantityAboveStockIsRejected() throws Exception {
        Long monitor = itemId("27-inch"); // stock 12
        mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content(body("stock-user", monitor, 13)))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownItemReturnsNotFound() throws Exception {
        mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content(body("u", 999999L, 1)))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidRequestReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"\",\"itemId\":1,\"quantity\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void removingItemEmptiesCart() throws Exception {
        Long charger = itemId("USB-C");
        MvcResult added = mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content(body("remove-user", charger, 1)))
                .andExpect(status().isCreated())
                .andReturn();

        Number id = JsonPath.read(added.getResponse().getContentAsString(), "$.items[0].id");
        String cartItemId = String.valueOf(id.longValue());

        mockMvc.perform(delete("/api/cart/items/" + cartItemId))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/cart/remove-user"))
                .andExpect(jsonPath("$.items.length()").value(0));
        mockMvc.perform(delete("/api/cart/items/" + cartItemId))
                .andExpect(status().isNotFound());
    }
}
