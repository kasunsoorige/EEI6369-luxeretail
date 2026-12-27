package com.luxeretail.inventory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifies inventory endpoint responses and reservation state transitions. */
@SpringBootTest
@ActiveProfiles("test")
class InventoryApiTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc api;

    /** Creates the API client and restores the test database to its baseline state. */
    @BeforeEach
    void resetStock() {
        api = MockMvcBuilders.webAppContextSetup(context).build();
        jdbc.update("DELETE FROM stock_reservations");
        jdbc.update("UPDATE stock SET available = 10, reserved = 0 WHERE product_id = 1");
        jdbc.update("UPDATE stock SET available = 25, reserved = 0 WHERE product_id = 2");
        jdbc.update("UPDATE stock SET available = 5, reserved = 0 WHERE product_id = 3");
    }

    /** Sends a reserve request with the supplied order, product, and quantity. */
    private ResultActions reserve(long orderId, long productId, int quantity) throws Exception {
        return api.perform(post("/api/inventory/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":%d,\"productId\":%d,\"quantity\":%d}"
                        .formatted(orderId, productId, quantity)));
    }

    /** Sends a confirmation or release request for the supplied order. */
    private ResultActions change(String action, long orderId) throws Exception {
        return api.perform(post("/api/inventory/" + action)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":%d}".formatted(orderId)));
    }

    /** Verifies that a response contains the expected available and reserved counts. */
    private static void expectStock(ResultActions result, int available, int reserved) throws Exception {
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(available))
                .andExpect(jsonPath("$.reserved").value(reserved));
    }

    /** Checks that stock listing, product lookup, and missing-product responses work. */
    @Test
    void listsStockAndFindsOneProduct() throws Exception {
        api.perform(get("/api/inventory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].productId").value(1));

        expectStock(api.perform(get("/api/inventory/2")), 25, 0);
        api.perform(get("/api/inventory/99")).andExpect(status().isNotFound());
    }

    /** Ensures repeating an identical reservation does not reserve stock twice. */
    @Test
    void repeatedReserveOnlyTakesStockOnce() throws Exception {
        expectStock(reserve(1, 1, 2), 8, 2);
        expectStock(reserve(1, 1, 2), 8, 2);
    }

    /** Rejects reuse of an order ID with a different product or quantity. */
    @Test
    void sameOrderCannotReserveSomethingDifferent() throws Exception {
        reserve(1, 1, 2);

        reserve(1, 1, 3).andExpect(status().isConflict());
        reserve(1, 2, 2).andExpect(status().isConflict());
    }

    /** Ensures confirmation consumes the reserved count once and prevents release. */
    @Test
    void confirmConsumesReservedStockOnlyOnce() throws Exception {
        reserve(1, 1, 2);

        expectStock(change("confirm", 1), 8, 0);
        expectStock(change("confirm", 1), 8, 0);
        expectStock(reserve(1, 1, 2), 8, 0);
        change("release", 1).andExpect(status().isConflict());
    }

    /** Ensures release restores stock once and prevents later confirmation or reservation. */
    @Test
    void releaseRestoresStockOnlyOnce() throws Exception {
        reserve(1, 1, 2);

        expectStock(change("release", 1), 10, 0);
        expectStock(change("release", 1), 10, 0);
        change("confirm", 1).andExpect(status().isConflict());
        reserve(1, 1, 2).andExpect(status().isConflict());
    }

    /** Returns not-found responses when an order has no reservation. */
    @Test
    void unknownReservationIsNotFound() throws Exception {
        change("confirm", 404).andExpect(status().isNotFound());
        change("release", 404).andExpect(status().isNotFound());
    }

    /** Rejects non-positive quantities and order IDs through request validation. */
    @Test
    void invalidRequestsAreRejected() throws Exception {
        reserve(1, 1, 0).andExpect(status().isBadRequest());
        change("confirm", -1).andExpect(status().isBadRequest());
    }
}
