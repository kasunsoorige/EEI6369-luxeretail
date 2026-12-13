package com.luxeretail.inventory;

/**
 * The JSON body sent to /reserve and /release, for example:
 * { "productId": 1, "quantity": 2 }
 */
public record StockRequest(Long productId, int quantity) {
}
