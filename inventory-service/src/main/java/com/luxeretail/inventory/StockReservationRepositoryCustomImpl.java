package com.luxeretail.inventory;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class StockReservationRepositoryCustomImpl
        implements StockReservationRepositoryCustom {

    private final JdbcTemplate jdbc;
    private final boolean postgres;

    public StockReservationRepositoryCustomImpl(JdbcTemplate jdbc)
            throws java.sql.SQLException {

        this.jdbc = jdbc;

        this.postgres = jdbc.getDataSource()
                .getConnection()
                .getMetaData()
                .getDatabaseProductName()
                .equalsIgnoreCase("PostgreSQL");
    }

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