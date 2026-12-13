package com.luxeretail.payment;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A payment "receipt" - one row of the "payments" table.
 *
 * status is "SUCCESS" or "FAILED". The Order Service only looks at this field.
 */
@Table("payments")
public record Payment(
        @Id Long id,
        Long orderId,
        String customerId,
        BigDecimal amount,
        String status,
        String message,
        Instant createdAt
) {
}
