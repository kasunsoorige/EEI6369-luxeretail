package com.luxeretail.inventory;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class StockReservationRepositoryCustomImpl
        implements StockReservationRepositoryCustom {

    private final JdbcTemplate jdbc;
    private final boolean postgres;

    /** Detects the active database product to select a compatible insert strategy. */
    public StockReservationRepositoryCustomImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;

        String database = jdbc.execute((ConnectionCallback<String>) connection ->
                connection.getMetaData().getDatabaseProductName());

        this.postgres = "PostgreSQL".equalsIgnoreCase(database);
    }

    /** Inserts a RESERVED record only if the order has no reservation already. */
    @Override
    public int createIfAbsent(
            Long orderId,
            Long productId,
            int quantity) {

        if (postgres) {
            return jdbc.update("""
                    INSERT INTO stock_reservations
                        (order_id, product_id, quantity, status)
                    VALUES (?, ?, ?, 'RESERVED')
                    ON CONFLICT (order_id) DO NOTHING
                    """,
                    orderId, productId, quantity);
        }

        return jdbc.update("""
                INSERT INTO stock_reservations
                    (order_id, product_id, quantity, status)
                SELECT ?, ?, ?, 'RESERVED'
                WHERE NOT EXISTS (
                    SELECT 1
                    FROM stock_reservations
                    WHERE order_id = ?
                )
                """,
                orderId, productId, quantity, orderId);
    }
}