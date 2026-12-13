package com.luxeretail.order;

/**
 * What the shopper's browser sends when they click "Buy":
 * { "customerId": "kasun", "productId": 1, "quantity": 2 }
 *
 * Notice there is NO price here. The Order Service asks the Product Service
 * for the price itself, so a shopper can't send a fake low price.
 */
public record OrderRequest(String customerId, Long productId, int quantity) {
}
