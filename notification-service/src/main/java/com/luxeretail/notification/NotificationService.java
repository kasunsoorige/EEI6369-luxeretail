package com.luxeretail.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Pretends to send emails/SMS. It writes the message to the log and stores it
 * in this service's own PostgreSQL database (notification_db), so the web page
 * can show what was "sent" - even after a restart.
 *
 * In a real system:
 *  - this would call an email/SMS provider (e.g. Azure Communication Services, Amazon SES/SNS);
 *  - the Order Service would drop a message in a QUEUE (Azure Service Bus / Amazon SQS)
 *    and this service would pick it up later. Then a slow email system can never
 *    slow down checkout, and no message is lost if this service is briefly down.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public Notification send(NotificationRequest request) {
        Notification notification = notifications.save(new Notification(
                null,                      // the database picks the id
                request.customerId(),
                request.orderId(),
                request.message(),
                Instant.now()));

        log.info("[EMAIL to {}] {}", notification.customerId(), notification.message());
        return notification;
    }

    public List<Notification> findAll() {
        return notifications.findAll(Sort.by("id"));
    }
}
