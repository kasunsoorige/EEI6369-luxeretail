package com.luxeretail.inventory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Another request changes the same rows between our read and our update. */
class InventoryServiceConflictTest {

    private final StockRepository stock = mock(StockRepository.class);
    private final StockReservationRepository reservations = mock(StockReservationRepository.class);
    private final InventoryService service = new InventoryService(stock, reservations);

    @BeforeEach
    void reservedOrder() {
        OffsetDateTime now = OffsetDateTime.now();
        when(reservations.findById(1L)).thenReturn(Optional.of(
                new StockReservation(1L, 7L, 2, "RESERVED", now, now)));
    }

    @Test
    void confirmFailsWhenReservationChangedMeanwhile() {
        assertThatThrownBy(() -> service.confirm(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unable to confirm reservation");
    }

    @Test
    void confirmFailsWhenReservedStockIsMissing() {
        when(reservations.confirm(1L)).thenReturn(1);

        assertThatThrownBy(() -> service.confirm(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unable to consume reserved stock");
    }

    @Test
    void releaseFailsWhenReservationChangedMeanwhile() {
        assertThatThrownBy(() -> service.release(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unable to release reservation");
    }

    @Test
    void releaseFailsWhenReservedStockIsMissing() {
        when(reservations.release(1L)).thenReturn(1);

        assertThatThrownBy(() -> service.release(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unable to restore reserved stock");
    }
}
