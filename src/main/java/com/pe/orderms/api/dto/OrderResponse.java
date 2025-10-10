package com.pe.orderms.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String status,
        BigDecimal total,
        String reservationId,
        List<Item> items
) {
    public record Item(String sku, int qty, BigDecimal price) {}
}