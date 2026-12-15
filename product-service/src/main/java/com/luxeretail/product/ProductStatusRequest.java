
package com.luxeretail.product;

import jakarta.validation.constraints.NotNull;

public record ProductStatusRequest(
        @NotNull Boolean active
) {}
