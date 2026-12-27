
package com.luxeretail.notification;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Table("notifications")
public record Notification(
        @Id Long id,
        String customerId,
        Long orderId,
        @Column("notification_type") String type,
        String message,
        @Column("is_read") boolean isRead,
        Instant sentAt
) {
}
