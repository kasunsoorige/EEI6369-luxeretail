package com.luxeretail.order;

import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;

/**
 * Talks to the "orders" table in this service's own PostgreSQL database (order_db).
 * save() with id = null -> INSERT (the database picks the id); otherwise UPDATE.
 */
public interface OrderRepository extends ListCrudRepository<Order, Long>,
        ListPagingAndSortingRepository<Order, Long> {
}
