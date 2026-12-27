
package com.luxeretail.inventory;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.OffsetDateTime;

/** Persists the product, quantity, status, and timestamps for an order reservation. */
@Table("stock_reservations")
public record StockReservation(
        @Id Long orderId,
        Long productId,
        int quantity,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
