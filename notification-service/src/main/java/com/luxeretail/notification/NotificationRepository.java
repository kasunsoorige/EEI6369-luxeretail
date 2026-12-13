package com.luxeretail.notification;

import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;

/** Talks to the "notifications" table in PostgreSQL (Spring Data writes the SQL for us). */
public interface NotificationRepository extends ListCrudRepository<Notification, Long>,
        ListPagingAndSortingRepository<Notification, Long> {
}
