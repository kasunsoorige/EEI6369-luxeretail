
package com.luxeretail.inventory;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class InventoryService {

    private final StockRepository stock;
    private final StockReservationRepository reservations;

    /** Creates the service with repositories for stock and reservation records. */
    public InventoryService(
            StockRepository stock,
            StockReservationRepository reservations) {
        this.stock = stock;
        this.reservations = reservations;
    }

    /** Returns stock for every product in ascending product-ID order. */
    public List<Stock> findAll() {
        return stock.findAll(Sort.by("productId"));
    }

    /** Returns the stock record for a product, or responds with 404 if it is absent. */
    public Stock find(Long productId) {
        return stock.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No stock record for product " + productId
                ));
    }

    /**
     * Creates an idempotent reservation and moves its quantity from available
     * stock to reserved stock. Conflicting or insufficient reservations fail
     * with HTTP 409.
     */
    @Transactional
    public Stock reserve(ReserveStockRequest request) {

        checkQuantity(request.quantity());

        int created = reservations.createIfAbsent(
                request.orderId(),
                request.productId(),
                request.quantity()
        );

        if (created == 0) {
            StockReservation existing = reservations.findById(request.orderId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Unable to create reservation"
                    ));

            if (!existing.productId().equals(request.productId())
                    || existing.quantity() != request.quantity()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Order already has a different stock reservation"
                );
            }

            if ("RESERVED".equals(existing.status())
                    || "CONFIRMED".equals(existing.status())) {
                return find(existing.productId());
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This order's reservation has already been released"
            );
        }

        if (stock.reserve(request.productId(), request.quantity()) == 0) {
            Stock current = find(request.productId());

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Not enough stock: only " + current.available() + " left"
            );
        }

        return find(request.productId());
    }

    /**
     * Confirms an existing reservation and removes its quantity from reserved
     * stock. Repeated confirmation returns the current stock without consuming
     * the quantity again.
     */
    @Transactional
    public Stock confirm(Long orderId) {

        StockReservation reservation = reservations.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reservation not found for order " + orderId
                ));

        if ("CONFIRMED".equals(reservation.status())) {
            return find(reservation.productId());
        }

        if (!"RESERVED".equals(reservation.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reservation cannot be confirmed: " + reservation.status()
            );
        }

        if (reservations.confirm(orderId) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to confirm reservation"
            );
        }

        if (stock.consumeReserved(
                reservation.productId(),
                reservation.quantity()
        ) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to consume reserved stock"
            );
        }

        return find(reservation.productId());
    }

    /**
     * Marks an active reservation as released and returns its quantity to
     * available stock. Repeated release returns the current stock unchanged.
     */
    @Transactional
    public Stock release(Long orderId) {

        StockReservation reservation = reservations.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reservation not found for order " + orderId
                ));

        if ("RELEASED".equals(reservation.status())) {
            return find(reservation.productId());
        }

        if (!"RESERVED".equals(reservation.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reservation cannot be released: " + reservation.status()
            );
        }

        if (reservations.release(orderId) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to release reservation"
            );
        }

        if (stock.release(
                reservation.productId(),
                reservation.quantity()
        ) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to restore reserved stock"
            );
        }

        return find(reservation.productId());
    }

    /** Rejects a reservation quantity that cannot represent a positive stock amount. */
    private static void checkQuantity(int quantity) {
        if (quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be at least 1"
            );
        }
    }
}
