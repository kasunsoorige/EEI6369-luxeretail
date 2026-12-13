package com.luxeretail.notification;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

/** A message we "sent" to a customer - one row of the "notifications" table. */
@Table("notifications")
public record Notification(@Id Long id, String customerId, Long orderId, String message, Instant sentAt) {
}
