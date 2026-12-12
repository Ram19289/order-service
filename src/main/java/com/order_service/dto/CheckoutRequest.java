package com.order_service.dto;

import jakarta.validation.constraints.NotBlank;

public record CheckoutRequest(@NotBlank String userId) {
}
