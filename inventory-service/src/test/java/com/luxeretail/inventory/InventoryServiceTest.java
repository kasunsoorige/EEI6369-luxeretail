
package com.luxeretail.inventory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class InventoryServiceTest {

    @Autowired
    private InventoryService service;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void resetStock() {
        jdbc.update("DELETE FROM stock_reservations");
        jdbc.update("UPDATE stock SET available = 10, reserved = 0 WHERE product_id = 1");
        jdbc.update("UPDATE stock SET available = 25, reserved = 0 WHERE product_id = 2");
        jdbc.update("UPDATE stock SET available = 5, reserved = 0 WHERE product_id = 3");
    }

    @Test
    void reserveMovesItemsFromAvailableToReserved() {
        Stock after = service.reserve(new ReserveStockRequest(1001L, 1L, 2));

        assertThat(after.available()).isEqualTo(8);
        assertThat(after.reserved()).isEqualTo(2);
    }

    @Test
    void releaseGivesItemsBack() {
        service.reserve(new ReserveStockRequest(1002L, 1L, 2));

        Stock after = service.release(1002L);

        assertThat(after.available()).isEqualTo(10);
        assertThat(after.reserved()).isZero();
    }

    @Test
    void cannotReserveMoreThanAvailable() {
        assertThatThrownBy(() ->
                service.reserve(new ReserveStockRequest(1003L, 3L, 6)))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void unknownProductIsNotFound() {
        assertThatThrownBy(() ->
                service.reserve(new ReserveStockRequest(1004L, 99L, 1)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("No stock record");
    }

    @Test
    void neverOversellsUnderHeavyTraffic() throws InterruptedException {
        AtomicInteger sold = new AtomicInteger();
        ExecutorService shoppers = Executors.newFixedThreadPool(20);

        for (int i = 0; i < 100; i++) {
            long orderId = 2000L + i;

            shoppers.submit(() -> {
                try {
                    service.reserve(
                            new ReserveStockRequest(orderId, 3L, 1)
                    );
                    sold.incrementAndGet();
                } catch (ResponseStatusException outOfStock) {
                    // Expected for shoppers who cannot reserve stock.
                }
            });
        }

        shoppers.shutdown();
        boolean finished = shoppers.awaitTermination(30, TimeUnit.SECONDS);

        assertThat(finished).isTrue();
        assertThat(sold.get()).isEqualTo(5);
        assertThat(service.find(3L).available()).isZero();
        assertThat(service.find(3L).reserved()).isEqualTo(5);
    }
}
