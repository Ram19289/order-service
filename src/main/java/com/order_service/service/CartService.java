package com.order_service.service;

import com.order_service.entity.Cart;
import com.order_service.entity.CartItem;
import com.order_service.entity.Item;
import com.order_service.dto.AddToCartRequest;
import com.order_service.dto.CartResponse;
import com.order_service.event.CartUpdatedEvent;
import com.order_service.repository.CartItemRepository;
import com.order_service.repository.CartRepository;
import com.order_service.repository.ItemRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ItemRepository itemRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CartService(CartRepository cartRepository,
                       CartItemRepository cartItemRepository,
                       ItemRepository itemRepository,
                       ApplicationEventPublisher eventPublisher) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.itemRepository = itemRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public CartResponse addItem(AddToCartRequest request) {
        Item item = itemRepository.findById(request.itemId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Item " + request.itemId() + " not found"));

        Cart cart = cartRepository.findByUserId(request.userId()).orElseGet(() -> {
            Cart created = new Cart();
            created.setUserId(request.userId());
            return cartRepository.save(created);
        });

        CartItem line = cartItemRepository.findByCartIdAndItemId(cart.getId(), item.getId())
                .orElseGet(() -> {
                    CartItem created = new CartItem();
                    created.setCart(cart);
                    created.setItem(item);
                    created.setQuantity(0);
                    cart.getItems().add(created);
                    return created;
                });

        int newQuantity = line.getQuantity() + request.quantity();
        if (newQuantity > item.getStock()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only " + item.getStock() + " in stock for '" + item.getName() + "'");
        }
        line.setQuantity(newQuantity);
        cartItemRepository.save(line);

        CartResponse response = toResponse(request.userId(), cart);
        eventPublisher.publishEvent(cartEvent(CartUpdatedEvent.Action.ITEM_ADDED, item, newQuantity, response));
        return response;
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(String userId) {
        return cartRepository.findByUserId(userId)
                .map(cart -> toResponse(userId, cart))
                .orElseGet(() -> new CartResponse(userId, List.of(), BigDecimal.ZERO));
    }

    @Transactional
    public void removeItem(Long cartItemId) {
        CartItem line = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Cart item " + cartItemId + " not found"));
        Cart cart = line.getCart();
        Item item = line.getItem();
        cart.getItems().remove(line); // orphanRemoval deletes the row

        CartResponse response = toResponse(cart.getUserId(), cart);
        eventPublisher.publishEvent(cartEvent(CartUpdatedEvent.Action.ITEM_REMOVED, item, 0, response));
    }

    private CartUpdatedEvent cartEvent(CartUpdatedEvent.Action action, Item item, int quantity, CartResponse cart) {
        return new CartUpdatedEvent(cart.userId(), action, item.getId(), item.getName(), quantity,
                cart.items().size(), cart.total(), Instant.now());
    }

    private CartResponse toResponse(String userId, Cart cart) {
        List<CartResponse.Line> lines = cart.getItems().stream()
                .map(ci -> new CartResponse.Line(
                        ci.getId(),
                        ci.getItem().getId(),
                        ci.getItem().getName(),
                        ci.getItem().getPrice(),
                        ci.getQuantity(),
                        ci.getItem().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()))))
                .toList();
        BigDecimal total = lines.stream()
                .map(CartResponse.Line::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(userId, lines, total);
    }
}
