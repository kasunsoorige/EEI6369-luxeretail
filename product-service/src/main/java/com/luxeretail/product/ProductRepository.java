
package com.luxeretail.product;

import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends
        ListCrudRepository<Product, Long>,
        ListPagingAndSortingRepository<Product, Long> {

    List<Product> findAllByActiveTrueOrderByIdAsc();

    Optional<Product> findByIdAndActiveTrue(Long id);
}
