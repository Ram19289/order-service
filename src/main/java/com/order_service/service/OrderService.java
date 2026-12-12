package com.order_service.service;

import com.order_service.entity.Cart;
import com.order_service.entity.CartItem;
import com.order_service.entity.Item;
import com.order_service.entity.Order;
import com.order_service.entity.OrderItem;
import com.order_service.entity.OrderStatus;
import com.order_service.dto.OrderResponse;
import com.order_service.event.OrderCreatedEvent;
import com.order_service.repository.CartRepository;
import com.order_service.repository.OrderItemRepository;
import com.order_service.repository.OrderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OrderService(CartRepository cartRepository,
                        OrderRepository orderRepository,
                        OrderItemRepository orderItemRepository,
                        ApplicationEventPublisher eventPublisher) {
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Turns the user's cart into an order, reduces stock and empties the cart.
     * Everything happens in one transaction, so a failure changes nothing.
     */
    @Transactional
    public OrderResponse checkout(String userId) {
        Cart cart = cartRepository.findByUserId(userId)
                .filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "Cart is empty for user '" + userId + "'"));

        // Check stock for every line before changing anything
        for (CartItem line : cart.getItems()) {
            Item item = line.getItem();
            if (line.getQuantity() > item.getStock()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Only " + item.getStock() + " in stock for '" + item.getName() + "'");
            }
        }

        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(OrderStatus.CREATED);
        order.setCreatedAt(Instant.now());
        order.setTotal(BigDecimal.ZERO);
        order = orderRepository.save(order);

        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> lines = new ArrayList<>();
        for (CartItem line : cart.getItems()) {
            Item item = line.getItem();

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setItemId(item.getId());
            orderItem.setItemName(item.getName());
            orderItem.setPrice(item.getPrice());
            orderItem.setQuantity(line.getQuantity());
            lines.add(orderItemRepository.save(orderItem));

            total = total.add(item.getPrice().multiply(BigDecimal.valueOf(line.getQuantity())));
            item.setStock(item.getStock() - line.getQuantity());
        }
        order.setTotal(total);

        cart.getItems().clear(); // orphanRemoval deletes the cart lines

        OrderResponse response = toResponse(order, lines);
        eventPublisher.publishEvent(toEvent(response));
        return response;
    }

    private OrderCreatedEvent toEvent(OrderResponse order) {
        List<OrderCreatedEvent.Line> lines = order.items().stream()
                .map(l -> new OrderCreatedEvent.Line(l.itemId(), l.name(), l.price(), l.quantity()))
                .toList();
        return new OrderCreatedEvent(order.id(), order.userId(), order.total(),
                order.status().name(), lines, Instant.now());
    }

    private OrderResponse toResponse(Order order, List<OrderItem> items) {
        List<OrderResponse.Line> lines = items.stream()
                .map(oi -> new OrderResponse.Line(
                        oi.getItemId(),
                        oi.getItemName(),
                        oi.getPrice(),
                        oi.getQuantity(),
                        oi.getPrice().multiply(BigDecimal.valueOf(oi.getQuantity()))))
                .toList();
        return new OrderResponse(order.getId(), order.getUserId(), order.getStatus(),
                order.getTotal(), order.getCreatedAt(), lines);
    }
}
