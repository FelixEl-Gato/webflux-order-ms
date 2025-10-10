package com.pe.orderms.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Table("orders")
@Getter @Setter @Builder
@AllArgsConstructor
@NoArgsConstructor
public class Order {
    @Id
    private UUID id;
    private OrderStatus status;
    private BigDecimal totalAmount;
    private String reservationId;
    private String idempotencyKey;
}