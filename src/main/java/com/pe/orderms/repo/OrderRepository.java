package com.pe.orderms.repo;

import com.pe.orderms.domain.Order;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;
import java.util.UUID;

public interface OrderRepository extends ReactiveCrudRepository<Order, UUID> {
    Mono<Boolean> existsByIdempotencyKey(String idempotencyKey);
    Mono<Order> findByIdempotencyKey(String idempotencyKey);
}
