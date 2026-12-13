package com.luxeretail.inventory;

import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

/**
 * Talks to the "stock" table in PostgreSQL.
 *
 * reserve() and release() are ONE SQL statement each: the check
 * ("is there enough?") and the change happen together inside the database.
 * PostgreSQL locks the row while it updates it, so 100 shoppers hitting
 * the same product are handled one at a time - even if they reach
 * different copies of the Inventory Service.
 *
 * Both return the number of rows changed: 1 = it worked, 0 = it didn't.
 */
public interface StockRepository extends ListCrudRepository<Stock, Long>,
        ListPagingAndSortingRepository<Stock, Long> {

    @Modifying
    @Query("""
            UPDATE stock
               SET available = available - :quantity,
                   reserved  = reserved  + :quantity
             WHERE product_id = :productId
               AND available >= :quantity
            """)
    int reserve(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Modifying
    @Query("""
            UPDATE stock
               SET available = available + :quantity,
                   reserved  = reserved  - :quantity
             WHERE product_id = :productId
               AND reserved >= :quantity
            """)
    int release(@Param("productId") Long productId, @Param("quantity") int quantity);
}
