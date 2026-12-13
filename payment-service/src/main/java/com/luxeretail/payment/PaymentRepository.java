package com.luxeretail.payment;

import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;

import java.util.Optional;

/**
 * Talks to the "payments" table in PostgreSQL.
 * findByOrderId is turned into SQL automatically from its name:
 *   SELECT * FROM payments WHERE order_id = ?
 */
public interface PaymentRepository extends ListCrudRepository<Payment, Long>,
        ListPagingAndSortingRepository<Payment, Long> {

    Optional<Payment> findByOrderId(Long orderId);
}
