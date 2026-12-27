
package com.luxeretail.inventory;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Request body used to confirm or release the reservation for an order. */
public record OrderReservationRequest(
        @NotNull
        @Positive
        Long orderId
) {}
