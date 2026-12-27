ALTER TABLE notifications
    ADD COLUMN notification_type VARCHAR(50) NOT NULL DEFAULT 'ORDER_UPDATE';

ALTER TABLE notifications
    ADD COLUMN is_read BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX uk_notifications_order_type
    ON notifications (order_id, notification_type);