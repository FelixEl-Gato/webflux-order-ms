package com.pe.orderms.repo;

import com.pe.orderms.domain.OrderItem;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import java.util.UUID;

public interface OrderItemRepository extends ReactiveCrudRepository<OrderItem, UUID> {
    Flux<OrderItem> findByOrderId(UUID orderId);
}
