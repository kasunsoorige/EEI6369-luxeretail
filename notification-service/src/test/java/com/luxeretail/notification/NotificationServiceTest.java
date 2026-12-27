package com.luxeretail.notification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs against an in-memory H2 database (profile "test"); each test is rolled back afterwards. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NotificationServiceTest {

    @Autowired
    private NotificationService service;

    @Test
    void sentMessagesAreRemembered() {
        service.send(new NotificationRequest(
                "kasun",
                1L,
                "ORDER_CONFIRMED",
                "Your order #1 is confirmed!"
        ));

        service.send(new NotificationRequest(
                "nimali",
                2L,
                "ORDER_CONFIRMED",
                "Your order #2 is confirmed!"
        ));

        assertThat(service.findAll()).hasSize(2);
        assertThat(service.findAll().get(0).customerId()).isEqualTo("kasun");
    }
}