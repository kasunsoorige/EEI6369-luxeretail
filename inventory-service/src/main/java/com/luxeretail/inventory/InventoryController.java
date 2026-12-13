package com.luxeretail.inventory;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 *   GET  /api/inventory              -> stock of every product (the web page shows this)
 *   GET  /api/inventory/{productId}  -> stock of one product
 *   POST /api/inventory/reserve      -> put items aside   (called by the Order Service)
 *   POST /api/inventory/release      -> give items back   (called by the Order Service)
 */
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
    public Stock reserve(@RequestBody StockRequest request) {
        return inventoryService.reserve(request.productId(), request.quantity());
    }

    @PostMapping("/release")
    public Stock release(@RequestBody StockRequest request) {
        return inventoryService.release(request.productId(), request.quantity());
    }
}
