
package com.luxeretail.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationService.class);

    private static final String DEFAULT_TYPE = "ORDER_UPDATE";

    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public Notification send(NotificationRequest request) {

        String type = request.type() == null || request.type().isBlank()
                ? DEFAULT_TYPE
                : request.type().trim().toUpperCase();

        Notification existing = notifications
                .findByOrderIdAndType(request.orderId(), type)
                .orElse(null);

        if (existing != null) {
            return existing;
        }

        Notification notification = new Notification(
                null,
                request.customerId().trim(),
                request.orderId(),
                type,
                request.message().trim(),
                false,
                Instant.now()
        );

        try {
            notification = notifications.save(notification);
        } catch (DuplicateKeyException duplicate) {
            // A concurrent retry may have created the same notification.
            return notifications.findByOrderIdAndType(request.orderId(), type)
                    .orElseThrow(() -> duplicate);
        }

        log.info(
                "[{} to customer {}] {}",
                notification.type(),
                notification.customerId(),
                notification.message()
        );

        return notification;
    }

    public List<Notification> findAll() {
        return notifications.findAll(Sort.by("id"));
    }

        public Notification findById(Long id) {
        return notifications.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found: " + id
                ));
        }

    @Transactional
    public Notification markAsRead(Long id) {

        Notification existing = notifications.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found: " + id
                ));

        if (!existing.isRead()) {
            notifications.markAsRead(id);
        }

        return notifications.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found: " + id
                ));
    }
}
