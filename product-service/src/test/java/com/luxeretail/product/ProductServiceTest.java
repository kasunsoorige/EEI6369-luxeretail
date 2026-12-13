package com.luxeretail.product;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Automatic checks that run with "mvnw test".
 * If someone breaks the code later, these tests fail and the pipeline stops.
 *
 * @SpringBootTest starts the service with the "test" profile, which uses an
 * in-memory H2 database (see src/test/resources/application-test.properties).
 * Flyway creates the tables and sample data exactly like in PostgreSQL.
 * @Transactional undoes each test's changes afterwards, so tests don't affect each other.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProductServiceTest {

    @Autowired
    private ProductService service;

    @Test
    void startsWithThreeSampleProducts() {
        assertThat(service.findAll()).hasSize(3);
    }

    @Test
    void findsProductById() {
        assertThat(service.findById(1L).name()).isEqualTo("Galaxy Phone");
    }

    @Test
    void unknownProductIsNotFound() {
        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void addsNewProductWithNextId() {
        Product added = service.add("Tablet", "10 inch tablet", new BigDecimal("90000.00"));
        assertThat(added.id()).isGreaterThan(3L);
        assertThat(service.findById(added.id()).name()).isEqualTo("Tablet");
    }
}
