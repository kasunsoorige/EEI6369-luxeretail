package com.luxeretail.payment;

import java.math.BigDecimal;

/**
 * What the Order Service sends to ask for a payment:
 * { "orderId": 7, "customerId": "kasun", "amount": 250000.00 }
 */
public record PaymentRequest(Long orderId, String customerId, BigDecimal amount) {
}
