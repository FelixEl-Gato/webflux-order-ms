package com.pe.orderms.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Table("order_items")
@Getter @Setter @Builder
@AllArgsConstructor @NoArgsConstructor
public class OrderItem {
    @Id
    private UUID id;
    private UUID orderId;
    private String sku;
    private Integer qty;
    private BigDecimal price;
}
