
package com.luxeretail.order;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class InventoryClient {

    public static class OutOfStockException extends RuntimeException {
        public OutOfStockException(String message) {
            super(message);
        }
    }

    private final RestClient http;

    public InventoryClient(
            @Value("${luxeretail.inventory-url}") String baseUrl) {
        this.http = RestClient.create(baseUrl);
    }

    public void reserve(Long orderId, Long productId, int quantity) {
        try {
            http.post()
                    .uri("/api/inventory/reserve")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "orderId", orderId,
                            "productId", productId,
                            "quantity", quantity
                    ))
                    .retrieve()
                    .toBodilessEntity();

        } catch (HttpClientErrorException.Conflict e) {
            throw new OutOfStockException(
                    "Stock reservation failed: " + e.getResponseBodyAsString()
            );
        }
    }

    public void confirm(Long orderId) {
        http.post()
                .uri("/api/inventory/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("orderId", orderId))
                .retrieve()
                .toBodilessEntity();
    }

    public void release(Long orderId) {
        http.post()
                .uri("/api/inventory/release")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("orderId", orderId))
                .retrieve()
                .toBodilessEntity();
    }
}
