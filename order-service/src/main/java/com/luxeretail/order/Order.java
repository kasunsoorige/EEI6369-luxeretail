package com.luxeretail.order;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * An order and how it ended - one row of the "orders" table
 * (not "order": ORDER is a reserved word in SQL).
 *
 * status can be:
 *   PENDING        - checkout is still running (saved first, so the order gets its id)
 *   CONFIRMED      - stock reserved and payment succeeded
 *   OUT_OF_STOCK   - not enough stock, nothing was charged
 *   PAYMENT_FAILED - payment declined, so the reserved stock was given back
 *   FAILED         - another service was down, stock (if any) was given back
 */
@Table("orders")
public record Order(
        @Id Long id,
        String customerId,
        Long productId,
        String productName,
        int quantity,
        BigDecimal totalAmount,
        String status,
        String message,
        Instant createdAt
) {
    /** A copy of this order with a new status and message (records can't be changed). */
    public Order withStatus(String newStatus, String newMessage) {
        return new Order(id, customerId, productId, productName, quantity, totalAmount,
                newStatus, newMessage, createdAt);
    }
}
