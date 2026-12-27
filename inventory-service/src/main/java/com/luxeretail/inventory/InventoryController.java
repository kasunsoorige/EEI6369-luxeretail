
package com.luxeretail.inventory;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<Stock> getAll() {
        return inventoryService.findAll();
    }

    @GetMapping("/{productId}")
    public Stock getOne(@PathVariable Long productId) {
        return inventoryService.find(productId);
    }

    @PostMapping("/reserve")
    public Stock reserve(
            @Valid @RequestBody ReserveStockRequest request) {
        return inventoryService.reserve(request);
    }

    @PostMapping("/confirm")
    public Stock confirm(
            @Valid @RequestBody OrderReservationRequest request) {
        return inventoryService.confirm(request.orderId());
    }

    @PostMapping("/release")
    public Stock release(
            @Valid @RequestBody OrderReservationRequest request) {
        return inventoryService.release(request.orderId());
    }
}
