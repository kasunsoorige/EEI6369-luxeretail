
package com.luxeretail.order;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OrderRequest(
        @NotBlank
        @Size(max = 100)
        String customerId,

        @NotNull
        @Min(1)
        Long productId,

        @Min(1)
        @Max(10)
        int quantity
) {}
