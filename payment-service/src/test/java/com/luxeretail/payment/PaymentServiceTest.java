package com.luxeretail.payment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs against an in-memory H2 database (profile "test"); each test is rolled back afterwards. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PaymentServiceTest {

    @Autowired
    private PaymentService service;

    @Test
    void approvesAmountWithinCardLimit() {
        Payment p = service.pay(new PaymentRequest(1L, "kasun", new BigDecimal("250000.00")));
        assertThat(p.status()).isEqualTo("SUCCESS");
        assertThat(p.id()).isNotNull();
    }

    @Test
    void declinesAmountAboveCardLimit() {
        Payment p = service.pay(new PaymentRequest(2L, "kasun", new BigDecimal("1250000.00")));
        assertThat(p.status()).isEqualTo("FAILED");
    }

    @Test
    void sameOrderIsNeverChargedTwice() {
        Payment first = service.pay(new PaymentRequest(3L, "kasun", new BigDecimal("15000.00")));
        Payment second = service.pay(new PaymentRequest(3L, "kasun", new BigDecimal("15000.00")));

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(service.findAll()).hasSize(1);
    }
}
