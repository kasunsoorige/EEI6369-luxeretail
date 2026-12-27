
package com.luxeretail.inventory;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    /** Creates the controller with the inventory operations it delegates to. */
    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    /** GET /api/inventory returns all stock records ordered by product ID. */
    @GetMapping
    public List<Stock> getAll() {
        return inventoryService.findAll();
    }

    /** GET /api/inventory/{productId} returns one product's stock or a 404. */
    @GetMapping("/{productId}")
    public Stock getOne(@PathVariable Long productId) {
        return inventoryService.find(productId);
    }

    /** POST /api/inventory/reserve reserves the requested quantity for an order. */
    @PostMapping("/reserve")
    public Stock reserve(
            @Valid @RequestBody ReserveStockRequest request) {
        return inventoryService.reserve(request);
    }

    /** POST /api/inventory/confirm confirms an order's reservation and consumes it. */
    @PostMapping("/confirm")
    public Stock confirm(
            @Valid @RequestBody OrderReservationRequest request) {
        return inventoryService.confirm(request.orderId());
    }

    /** POST /api/inventory/release releases an order's reservation back to available stock. */
    @PostMapping("/release")
    public Stock release(
            @Valid @RequestBody OrderReservationRequest request) {
        return inventoryService.release(request.orderId());
    }
}
