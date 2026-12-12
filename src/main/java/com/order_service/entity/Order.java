package com.order_service.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity @Table(name = "order_table") @Getter
@Setter
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    String userId;
    @Column(precision = 10, scale = 2) BigDecimal total;
    @Enumerated(EnumType.STRING)
    OrderStatus status;
    Instant createdAt;
}
