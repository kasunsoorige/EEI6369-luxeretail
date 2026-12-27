
package com.luxeretail.order;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;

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
        Instant createdAt,
        Instant updatedAt
) {
    public Order withStatus(String newStatus, String newMessage) {
        return new Order(
                id,
                customerId,
                productId,
                productName,
                quantity,
                totalAmount,
                newStatus,
                newMessage,
                createdAt,
                Instant.now()
        );
    }
}
