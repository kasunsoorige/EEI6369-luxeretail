package com.luxeretail.inventory;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/** Represents a product's available and reserved quantities in the stock table. */
@Table("stock")
public record Stock(@Id Long productId, int available, int reserved) {
}
