package com.luxeretail.inventory;

import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StockReservationRepositoryCustomImplTest {

    /** Verifies the database connection is returned to the pool after product detection. */
    @Test
    void returnsItsConnectionToThePool() {
        try (HikariDataSource pool = new HikariDataSource()) {
            pool.setJdbcUrl("jdbc:h2:mem:connection-test");
            pool.setMaximumPoolSize(1);

            assertThat(new StockReservationRepositoryCustomImpl(new JdbcTemplate(pool))).isNotNull();

            assertThat(pool.getHikariPoolMXBean().getActiveConnections()).isZero();
        }
    }

    /** Uses PostgreSQL's conflict-safe insert when creating a reservation. */
    @Test
    void usesOnConflictOnPostgres() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.execute(ArgumentMatchers.<ConnectionCallback<String>>any())).thenReturn("PostgreSQL");
        when(jdbc.update(contains("ON CONFLICT (order_id) DO NOTHING"), eq(1L), eq(2L), eq(3)))
                .thenReturn(1);

        int created = new StockReservationRepositoryCustomImpl(jdbc).createIfAbsent(1L, 2L, 3);

        assertThat(created).isEqualTo(1);
    }
}
