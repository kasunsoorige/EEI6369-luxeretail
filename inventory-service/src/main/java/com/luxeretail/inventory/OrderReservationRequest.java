
package com.luxeretail.inventory;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderReservationRequest(
        @NotNull
        @Positive
        Long orderId
) {}
