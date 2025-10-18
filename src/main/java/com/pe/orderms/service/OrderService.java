package com.pe.orderms.service;

// service/OrderService.java
import com.pe.orderms.api.dto.CreateOrderRequest;
import com.pe.orderms.domain.Order;
import com.pe.orderms.domain.OrderItem;
import com.pe.orderms.domain.OrderStatus;
import com.pe.orderms.inventory.InventoryClient;
import com.pe.orderms.repo.OrderItemRepository;
import com.pe.orderms.repo.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orders;
    private final OrderItemRepository itemsRepo;
    private final InventoryClient inventory;
    private final TransactionalOperator tx;

    public Mono<Order> createOrder(String idempotencyKey, List<CreateOrderRequest.Item> items) {
        // Idempotencia: si ya existe por ese key, retorna
        return orders.findByIdempotencyKey(idempotencyKey)
                .switchIfEmpty(
                        // crear nuevo pedido en transacción
                        tx.transactional(
                                Mono.defer(() -> {
                                    BigDecimal total = items.stream()
                                            .map(i -> i.price().multiply(BigDecimal.valueOf(i.qty())))
                                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                                    Order o = Order.builder()
//                                            .id(UUID.randomUUID())
                                            .status(OrderStatus.PENDING_STOCK)
                                            .totalAmount(total)
                                            .idempotencyKey(idempotencyKey)
                                            .build();

                                    return orders.save(o)
                                            .flatMap(saved ->
                                                    Flux.fromIterable(items)
                                                            .map(i -> OrderItem.builder()
//                                                                    .id(UUID.randomUUID())
                                                                    .orderId(saved.getId())
                                                                    .sku(i.sku())
                                                                    .qty(i.qty())
                                                                    .price(i.price())
                                                                    .build())
                                                            .collectList()
                                                            .flatMap(list -> itemsRepo.saveAll(list).then(Mono.just(saved))));
                                })
                        )
                )
                .flatMap(o -> {
                    // Llamar a Inventory para reservar (TTL de ejemplo: 300s)
                    List<Map<String, Object>> itemMaps = (items == null || items.isEmpty())
                            ? List.<Map<String, Object>>of()
                            : items.stream().map(i -> Map.<String, Object>of(
                                    "sku", i.sku(),
                                    "qty", i.qty()
                            )).toList();

                    return inventory.reserve(o.getIdempotencyKey(), o.getId().toString(), itemMaps, 300)
                            .flatMap(res -> {
                                // Actualiza la orden con reservationId; confirma si aplica
                                o.setReservationId(res.reservationId());
                                if ("PENDING".equalsIgnoreCase(res.status()) || "CONFIRMED".equalsIgnoreCase(res.status())) {
                                    return orders.save(o)
                                            .then(inventory.confirm(res.reservationId()))
                                            .then(Mono.defer(() -> {
                                                o.setStatus(OrderStatus.CONFIRMED);
                                                return orders.save(o);
                                            }));
                                }
                                // Rechazado
                                o.setStatus(OrderStatus.REJECTED);
                                return orders.save(o);
                            })
                            .onErrorResume(ex -> {
                                // Compensación ante error/timeout: cancelar reserva si la hubo
                                if (o.getReservationId() != null) {
                                    return inventory.cancel(o.getReservationId())
                                            .onErrorResume(e -> Mono.empty())
                                            .then(Mono.defer(() -> { o.setStatus(OrderStatus.CANCELLED); return orders.save(o); }));
                                }
                                o.setStatus(OrderStatus.CANCELLED);
                                return orders.save(o);
                            });
                });
    }

    public Mono<Order> get(UUID id) { return orders.findById(id); }
    public Flux<OrderItem> items(UUID orderId) { return itemsRepo.findByOrderId(orderId); }
}
