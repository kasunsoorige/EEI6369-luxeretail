package com.luxeretail.notification;

/**
 * What the Order Service sends after a successful order:
 * { "customerId": "kasun", "orderId": 7, "message": "Your order #7 is confirmed!" }
 */
public record NotificationRequest(String customerId, Long orderId, String message) {
}
