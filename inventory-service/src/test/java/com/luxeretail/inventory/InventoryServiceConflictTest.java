package com.luxeretail.inventory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Verifies conflicts when a reservation or its stock changes during an operation. */
class InventoryServiceConflictTest {

    private final StockRepository stock = mock(StockRepository.class);
    private final StockReservationRepository reservations = mock(StockReservationRepository.class);
    private final InventoryService service = new InventoryService(stock, reservations);

    /** Provides an active reservation for the service operations under test. */
    @BeforeEach
    void reservedOrder() {
        OffsetDateTime now = OffsetDateTime.now();
        when(reservations.findById(1L)).thenReturn(Optional.of(
                new StockReservation(1L, 7L, 2, "RESERVED", now, now)));
    }

    /** Fails if another operation changes the reservation before confirmation. */
    @Test
    void confirmFailsWhenReservationChangedMeanwhile() {
        assertThatThrownBy(() -> service.confirm(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unable to confirm reservation");
    }

    /** Fails if the reserved stock cannot be consumed after status confirmation. */
    @Test
    void confirmFailsWhenReservedStockIsMissing() {
        when(reservations.confirm(1L)).thenReturn(1);

        assertThatThrownBy(() -> service.confirm(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unable to consume reserved stock");
    }

    /** Fails if another operation changes the reservation before release. */
    @Test
    void releaseFailsWhenReservationChangedMeanwhile() {
        assertThatThrownBy(() -> service.release(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unable to release reservation");
    }

    /** Fails if the reserved stock cannot be restored after status release. */
    @Test
    void releaseFailsWhenReservedStockIsMissing() {
        when(reservations.release(1L)).thenReturn(1);

        assertThatThrownBy(() -> service.release(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unable to restore reserved stock");
    }
}
