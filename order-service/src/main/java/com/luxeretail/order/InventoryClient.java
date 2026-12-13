package com.luxeretail.order;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Talks to the Inventory Service: reserve stock, or give it back. */
@Component
public class InventoryClient {

    /** Our own simple error meaning "the Inventory Service said there isn't enough stock". */
    public static class OutOfStockException extends RuntimeException {
        public OutOfStockException(String message) {
            super(message);
        }
    }

    private final RestClient http;

    public InventoryClient(@Value("${luxeretail.inventory-url}") String baseUrl) {
        this.http = RestClient.create(baseUrl);
    }

    /** POST /api/inventory/reserve  { "productId": 1, "quantity": 2 } */
    public void reserve(Long productId, int quantity) {
        try {
            http.post()
                    .uri("/api/inventory/reserve")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("productId", productId, "quantity", quantity))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.Conflict e) {
            // The Inventory Service answers 409 Conflict when stock is too low
            throw new OutOfStockException("Sorry, not enough stock left");
        }
    }

    /** POST /api/inventory/release  - the "undo" for reserve() */
    public void release(Long productId, int quantity) {
        http.post()
                .uri("/api/inventory/release")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("productId", productId, "quantity", quantity))
                .retrieve()
                .toBodilessEntity();
    }
}
