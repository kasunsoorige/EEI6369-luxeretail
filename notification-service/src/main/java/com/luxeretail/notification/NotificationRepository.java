
package com.luxeretail.notification;

import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface NotificationRepository extends
        ListCrudRepository<Notification, Long>,
        ListPagingAndSortingRepository<Notification, Long> {

    Optional<Notification> findByOrderIdAndType(Long orderId, String type);

    @Modifying
    @Query("""
            UPDATE notifications
               SET is_read = TRUE
             WHERE id = :id
            """)
    int markAsRead(@Param("id") Long id);
}
