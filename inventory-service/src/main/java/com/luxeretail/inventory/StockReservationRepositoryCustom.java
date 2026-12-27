package com.luxeretail.inventory;

public interface StockReservationRepositoryCustom {

    /** Creates a reservation if absent; returns the number of rows inserted. */
    int createIfAbsent(
            Long orderId,
            Long productId,
            int quantity
    );
}