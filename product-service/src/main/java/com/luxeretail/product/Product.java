package com.luxeretail.product;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;

/**
 * One product in the shop - one row of the "products" table.
 *
 * A "record" is a short way to write a class that just holds data.
 * Java automatically creates the constructor and the getters for us
 * (product.name(), product.price(), ...).
 *
 * Spring turns it into JSON automatically, for example:
 * { "id": 1, "name": "Galaxy Phone", "description": "...", "price": 250000.00 }
 *
 * @Table / @Id tell Spring Data JDBC which table this record is stored in and
 * which column is the primary key. When id is null, saving it INSERTs a new
 * row and PostgreSQL picks the next id.
 *
 * We use BigDecimal (not double) for money because double can't store
 * some decimal numbers exactly (0.1 + 0.2 = 0.30000000000000004).
 */
@Table("products")
public record Product(@Id Long id, String name, String description, BigDecimal price) {
}
