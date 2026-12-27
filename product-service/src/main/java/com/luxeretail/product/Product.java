
package com.luxeretail.product;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Table("products")
public record Product(
        @Id
        Long id,

        String name,

        String description,

        BigDecimal price,

        @Column("is_active")
        boolean active,

        @Column("created_at")
        OffsetDateTime createdAt,

        @Column("updated_at")
        OffsetDateTime updatedAt
) {}
