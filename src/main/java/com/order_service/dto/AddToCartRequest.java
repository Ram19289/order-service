package com.order_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AddToCartRequest(
        @NotBlank String userId,
        @NotNull Long itemId,
        @NotNull @Min(1) @Max(99) Integer quantity) {
}
