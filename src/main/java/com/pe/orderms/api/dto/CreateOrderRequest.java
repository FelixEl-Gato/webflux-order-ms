package com.pe.orderms.api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record CreateOrderRequest(
        @NotBlank String idempotencyKey,
        @NotNull @Size(min=1) List<Item> items
) {
    public record Item(@NotBlank String sku,
                       @Positive int qty,
                       @Positive BigDecimal price) {}
}
