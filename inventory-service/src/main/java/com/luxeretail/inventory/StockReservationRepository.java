package com.luxeretail.inventory;

import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

public interface StockReservationRepository
        extends CrudRepository<StockReservation, Long>,
                StockReservationRepositoryCustom {

    /** Changes an order's status from RESERVED to CONFIRMED, if still active. */
    @Modifying
    @Query("""
            UPDATE stock_reservations
               SET status = 'CONFIRMED',
                   updated_at = CURRENT_TIMESTAMP
             WHERE order_id = :orderId
               AND status = 'RESERVED'
            """)
    int confirm(@Param("orderId") Long orderId);

    /** Changes an order's status from RESERVED to RELEASED, if still active. */
    @Modifying
    @Query("""
            UPDATE stock_reservations
               SET status = 'RELEASED',
                   updated_at = CURRENT_TIMESTAMP
             WHERE order_id = :orderId
               AND status = 'RESERVED'
            """)
    int release(@Param("orderId") Long orderId);
}