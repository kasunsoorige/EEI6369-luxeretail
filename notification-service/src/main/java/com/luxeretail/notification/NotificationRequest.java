
package com.luxeretail.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record NotificationRequest(
        @NotBlank @Size(max = 100) String customerId,
        @NotNull @Positive Long orderId,
        @Size(max = 50) String type,
        @NotBlank @Size(max = 2000) String message
) {
}
