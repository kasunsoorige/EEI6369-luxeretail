package com.luxeretail.order;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/** Talks to the Payment Service. */
@Component
public class PaymentClient {

    /** The Payment Service's reply. We only really need status and message. */
    public record PaymentResult(Long id, Long orderId, String customerId, BigDecimal amount,
                                String status, String message, Instant createdAt) {

        public boolean succeeded() {
            return "SUCCESS".equals(status);
        }
    }

    private final RestClient http;

    public PaymentClient(@Value("${luxeretail.payment-url}") String baseUrl) {
        this.http = RestClient.create(baseUrl);
    }

    /** POST /api/payments/process  { "orderId": 7, "customerId": "kasun", "amount": 250000.00 } */
    public PaymentResult pay(Long orderId, String customerId, BigDecimal amount) {
        return http.post()
                .uri("/api/payments/process")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("orderId", orderId, "customerId", customerId, "amount", amount))
                .retrieve()
                .body(PaymentResult.class);
    }
}
