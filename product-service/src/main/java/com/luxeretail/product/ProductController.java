package com.luxeretail.product;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The "front desk" of the Product Service: it receives web requests (HTTP)
 * and hands them to ProductService.
 *
 *   GET  /api/products       -> list all products
 *   GET  /api/products/{id}  -> one product (the Order Service uses this to get the price)
 *   POST /api/products       -> add a product
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    // Spring passes in ("injects") the ProductService for us
    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<Product> getAll() {
        return productService.findAll();
    }

    @GetMapping("/{id}")
    public Product getOne(@PathVariable Long id) {
        return productService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product add(@RequestBody Product product) {
        // The id in the request is ignored; the service picks the next free id
        return productService.add(product.name(), product.description(), product.price());
    }
}
