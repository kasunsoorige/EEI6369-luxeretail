
package com.luxeretail.product;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    // Retrieve all active products
    public List<Product> findAll() {
        return products.findAllByActiveTrueOrderByIdAsc();
    }

    // Retrieve one active product
    public Product findById(Long id) {
        return products.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found or inactive: " + id
                ));
    }

    // Create a new product
    public Product add(CreateProductRequest request) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        Product product = new Product(
                null,
                request.name().trim(),
                request.description(),
                request.price(),
                true,
                now,
                now
        );

        return products.save(product);
    }

    // Update an existing active product
    public Product update(Long id, UpdateProductRequest request) {
        Product existing = findById(id);

        Product updated = new Product(
                existing.id(),
                request.name().trim(),
                request.description(),
                request.price(),
                true,
                existing.createdAt(),
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        return products.save(updated);
    }

    // Deactivate a product without deleting it
    public void deactivate(Long id) {
        Product existing = findById(id);

        Product deactivated = new Product(
                existing.id(),
                existing.name(),
                existing.description(),
                existing.price(),
                false,
                existing.createdAt(),
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        products.save(deactivated);
    }
}
