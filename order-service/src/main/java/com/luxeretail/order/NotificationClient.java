package com.luxeretail.order;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Talks to the Notification Service. */
@Component
public class NotificationClient {

    private final RestClient http;

    public NotificationClient(@Value("${luxeretail.notification-url}") String baseUrl) {
        this.http = RestClient.create(baseUrl);
    }

    /** POST /api/notifications  { "customerId": "kasun", "orderId": 7, "message": "..." } */
    public void send(String customerId, Long orderId, String message) {
        http.post()
                .uri("/api/notifications")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("customerId", customerId, "orderId", orderId, "message", message))
                .retrieve()
                .toBodilessEntity();
    }
}
