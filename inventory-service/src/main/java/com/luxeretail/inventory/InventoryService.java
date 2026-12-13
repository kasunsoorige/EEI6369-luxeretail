package com.luxeretail.inventory;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Keeps track of stock and makes sure we NEVER sell more than we have.
 *
 * THE FLASH-SALE PROBLEM:
 * 5 watches left, 100 people click "Buy" at the same moment.
 * If two requests both read "5 left" and both write "4 left", we have sold
 * 2 watches but only counted 1. Do that enough times and we oversell.
 *
 * THE FIX:
 * We never do "read, then write" in Java. We send PostgreSQL one statement:
 *     UPDATE stock SET available = available - 2 ... WHERE available >= 2
 * The database locks the row, checks and subtracts in one step, and tells us
 * whether a row was changed. If not, there wasn't enough stock.
 * This works no matter how many copies of the Inventory Service are running,
 * because they all share the same database. (See StockRepository.)
 */
@Service
public class InventoryService {

    private final StockRepository stock;

    public InventoryService(StockRepository stock) {
        this.stock = stock;
    }

    public List<Stock> findAll() {
        return stock.findAll(Sort.by("productId"));
    }

    public Stock find(Long productId) {
        return stock.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No stock record for product " + productId));
    }

    /** Puts items aside for a customer. Fails with 409 Conflict if there aren't enough. */
    @Transactional
    public Stock reserve(Long productId, int quantity) {
        checkQuantity(quantity);
        if (stock.reserve(productId, quantity) == 0) {
            // Nothing changed: either the product is unknown (404) or stock is too low (409)
            Stock current = find(productId);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Not enough stock: only " + current.available() + " left");
        }
        return find(productId);
    }

    /** Gives reserved items back to the shelf (used when a payment fails). */
    @Transactional
    public Stock release(Long productId, int quantity) {
        checkQuantity(quantity);
        if (stock.release(productId, quantity) == 0) {
            find(productId);   // throws 404 if the product is unknown
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Can't release more than is reserved");
        }
        return find(productId);
    }

    private static void checkQuantity(int quantity) {
        if (quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be at least 1");
        }
    }
}
