package com.luxeretail.order;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

/**
 * Talks to the Product Service over HTTP.
 *
 * RestClient is Spring's tool for calling another web service, like a browser
 * that our Java code controls. The address comes from application.properties:
 *   - on your laptop:      http://localhost:8081
 *   - in docker-compose:   http://product-service:8081  (the container's name)
 *   - in the cloud:        whatever address the cloud gives the Product Service
 * Because the address is a setting, the same code runs everywhere.
 */
@Component
public class ProductClient {

    /** The parts of the Product Service's reply that we read. */
    public record ProductInfo(Long id, String name, String description, BigDecimal price) {
    }

    private final RestClient http;

    public ProductClient(@Value("${luxeretail.product-url}") String baseUrl) {
        this.http = RestClient.create(baseUrl);
    }

    /** GET /api/products/{id} on the Product Service. */
    public ProductInfo getProduct(Long productId) {
        try {
            return http.get()
                    .uri("/api/products/{id}", productId)
                    .retrieve()
                    .body(ProductInfo.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product " + productId + " does not exist");
        }
    }
}
