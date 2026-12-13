package com.luxeretail.product;

import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;

/**
 * Talks to the "products" table in PostgreSQL.
 *
 * We only write this interface - Spring Data creates the code behind it:
 *   findAll(sort), findById(id), save(product), ... become SQL statements.
 */
public interface ProductRepository extends ListCrudRepository<Product, Long>,
        ListPagingAndSortingRepository<Product, Long> {
}
