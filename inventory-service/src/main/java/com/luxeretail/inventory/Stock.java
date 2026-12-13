package com.luxeretail.inventory;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/**
 * How many of one product we have - one row of the "stock" table.
 *
 *   available = can still be bought
 *   reserved  = put aside for a customer who is in the middle of paying
 *
 * Example: 10 phones, a customer reserves 2  ->  available 8, reserved 2.
 * If their payment fails, the 2 are "released"  ->  available 10, reserved 0.
 */
@Table("stock")
public record Stock(@Id Long productId, int available, int reserved) {
}
