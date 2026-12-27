
package com.luxeretail.inventory;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReserveStockRequest(
        @NotNull
        @Positive
        Long orderId,

        @NotNull
        @Positive
        Long productId,

        @Positive
        int quantity
) {}
