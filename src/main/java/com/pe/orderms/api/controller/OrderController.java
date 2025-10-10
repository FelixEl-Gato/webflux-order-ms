package com.pe.orderms.api.controller;

// api/OrderController.java
import com.pe.orderms.api.dto.CreateOrderRequest;
import com.pe.orderms.api.dto.OrderResponse;
import com.pe.orderms.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService service;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<OrderResponse> create(@Valid @RequestBody CreateOrderRequest req) {
        return service.createOrder(req.idempotencyKey(), req.items())
                .flatMap(order ->
                        service.items(order.getId())
                                .map(i -> new OrderResponse.Item(i.getSku(), i.getQty(), i.getPrice()))
                                .collectList()
                                .map(list -> new OrderResponse(
                                        order.getId(),
                                        order.getStatus().name(),
                                        order.getTotalAmount(),
                                        order.getReservationId(),
                                        list
                                )));
    }

    @GetMapping("/{id}")
    public Mono<OrderResponse> get(@PathVariable UUID id) {
        return service.get(id)
                .flatMap(order ->
                        service.items(order.getId())
                                .map(i -> new OrderResponse.Item(i.getSku(), i.getQty(), i.getPrice()))
                                .collectList()
                                .map(list -> new OrderResponse(
                                        order.getId(),
                                        order.getStatus().name(),
                                        order.getTotalAmount(),
                                        order.getReservationId(),
                                        list
                                )));
    }
}
