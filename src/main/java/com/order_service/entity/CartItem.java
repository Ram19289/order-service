package com.order_service.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "cart_item_table") @Getter
@Setter
public class CartItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.LAZY) Cart cart;
    @ManyToOne(optional = false) Item item;
    Integer quantity;
}
