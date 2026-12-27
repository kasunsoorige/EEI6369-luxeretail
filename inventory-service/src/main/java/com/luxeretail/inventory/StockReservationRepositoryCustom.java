package com.luxeretail.inventory;

public interface StockReservationRepositoryCustom {

    int createIfAbsent(
            Long orderId,
            Long productId,
            int quantity
    );
}