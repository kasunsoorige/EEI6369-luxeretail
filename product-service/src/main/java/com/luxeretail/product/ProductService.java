package com.luxeretail.product;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

/**
 * The "brain" of the Product Service: the product catalogue.
 *
 * Products are stored in this service's own PostgreSQL database (product_db),
 * so they survive restarts and every copy of the service sees the same list.
 * The sample products are inserted by the Flyway file V2__seed_products.sql.
 *
 * @Service tells Spring: "create one of these and give it to anyone who needs it".
 */
@Service
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    public List<Product> findAll() {
        return products.findAll(Sort.by("id"));
    }

    public Product findById(Long id) {
        // ResponseStatusException makes Spring reply with "404 Not Found" and this message
        return products.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product " + id + " not found"));
    }

    public Product add(String name, String description, BigDecimal price) {
        if (name == null || name.isBlank() || price == null || price.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name and a price of 0 or more are required");
        }
        // id = null -> INSERT; the database gives out the next free id
        return products.save(new Product(null, name, description, price));
    }
}
