
package com.luxeretail.payment;

import java.math.BigDecimal;

public record PaymentRequest(
        Long orderId,
        String customerId,
        BigDecimal amount
) {
}
