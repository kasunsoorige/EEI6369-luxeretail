
package com.luxeretail.inventory;

import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

public interface StockRepository extends ListCrudRepository<Stock, Long>,
        ListPagingAndSortingRepository<Stock, Long> {

    /** Atomically moves quantity from available stock to reserved stock. */
    @Modifying
    @Query("""
            UPDATE stock
               SET available = available - :quantity,
                   reserved  = reserved + :quantity
             WHERE product_id = :productId
               AND available >= :quantity
            """)
    int reserve(@Param("productId") Long productId, @Param("quantity") int quantity);

    /** Atomically returns quantity from reserved stock to available stock. */
    @Modifying
    @Query("""
            UPDATE stock
               SET available = available + :quantity,
                   reserved  = reserved - :quantity
             WHERE product_id = :productId
               AND reserved >= :quantity
            """)
    int release(@Param("productId") Long productId, @Param("quantity") int quantity);

    /** Removes quantity from reserved stock after an order is confirmed. */
    @Modifying
    @Query("""
            UPDATE stock
               SET reserved = reserved - :quantity
             WHERE product_id = :productId
               AND reserved >= :quantity
            """)
    int consumeReserved(@Param("productId") Long productId, @Param("quantity") int quantity);
}
