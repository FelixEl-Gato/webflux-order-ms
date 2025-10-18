package com.pe.orderms.inventory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.client.ReactiveOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.web.reactive.function.client.ServerOAuth2AuthorizedClientExchangeFilterFunction;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

@Component
public class InventoryClient {

    private final WebClient http;
    private final Duration timeout;
    private final int maxAttempts;
    private final long backoffMillis;

    public InventoryClient(
            WebClient.Builder builder,
            ReactiveOAuth2AuthorizedClientManager authorizedClientManager,
            @Value("${inventory.base-url}") String baseUrl,
            @Value("${inventory.timeout-seconds}") int timeoutSeconds,
            @Value("${inventory.retry.max-attempts}") int maxAttempts,
            @Value("${inventory.retry.backoff-millis}") long backoffMillis,
            @Value("${inventory.basic.user}") String user,
            @Value("${inventory.basic.pass}") String pass) {

        var oauth2 = new ServerOAuth2AuthorizedClientExchangeFilterFunction(authorizedClientManager);
        oauth2.setDefaultClientRegistrationId("inventory-cc");

        this.http = builder
                .baseUrl(baseUrl)
                .filter(oauth2) // <-- Bearer token automático (client_credentials)
                .build();

        this.timeout = Duration.ofSeconds(timeoutSeconds);
        this.maxAttempts = maxAttempts;
        this.backoffMillis = backoffMillis;
    }

    public Mono<ReservationResponse> reserve(String idempotencyKey, String orderId, List<Map<String, Object>> items, int ttlSeconds) {
        return http.post().uri("/reservations")
                .header("Idempotency-Key", idempotencyKey)
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .bodyValue(Map.of("orderId", orderId, "items", items, "ttlSeconds", ttlSeconds))
                .retrieve()
                .bodyToMono(ReservationResponse.class)
                .timeout(timeout)
                .retryWhen(Retry
                        .fixedDelay(maxAttempts - 1, Duration.ofMillis(backoffMillis))
                        .filter(ex -> ex instanceof TimeoutException
                                || ex instanceof WebClientResponseException.InternalServerError
                                || ex instanceof WebClientRequestException)) // ajusta por status/transient
                ;
    }

    public Mono<Void> confirm(String reservationId) {
        return http.post().uri("/reservations/{id}/confirm", reservationId)
                .retrieve().bodyToMono(Void.class).timeout(timeout);
    }

    public Mono<Void> cancel(String reservationId) {
        return http.post().uri("/reservations/{id}/cancel", reservationId)
                .retrieve().bodyToMono(Void.class).timeout(timeout);
    }

    public record ReservationResponse(String reservationId, String status, String expiresAt) {}
}
