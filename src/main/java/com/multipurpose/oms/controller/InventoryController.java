package com.multipurpose.oms.controller;

import com.multipurpose.oms.model.Inventory;
import com.multipurpose.oms.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Inventory", description = "Inventory management API")
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Get all inventory", description = "Retrieve all inventory items (Admin/Staff only)")
    public ResponseEntity<List<Inventory>> getAllInventory() {
        return ResponseEntity.ok(inventoryService.getAllInventory());
    }

    @GetMapping("/product/{productId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Get inventory by product", description = "Retrieve inventory for a specific product (Admin/Staff only)")
    public ResponseEntity<List<Inventory>> getInventoryByProduct(@PathVariable UUID productId) {
        return ResponseEntity.ok(inventoryService.getInventoryByProduct(productId));
    }

    @GetMapping("/product/{productId}/warehouse/{warehouseId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Get inventory by product and warehouse", description = "Retrieve inventory for a specific product in a warehouse (Admin/Staff only)")
    public ResponseEntity<Inventory> getInventoryByProductAndWarehouse(
            @PathVariable UUID productId, @PathVariable Long warehouseId) {
        return ResponseEntity.ok(inventoryService.getInventoryByProductAndWarehouse(productId, warehouseId));
    }

    @GetMapping("/product/{productId}/available")
    @Operation(summary = "Get available quantity", description = "Get total available quantity for a product")
    public ResponseEntity<Integer> getAvailableQuantity(@PathVariable UUID productId) {
        return ResponseEntity.ok(inventoryService.getTotalAvailableQuantity(productId));
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Get low stock items", description = "Retrieve items with low stock levels (Admin/Staff only)")
    public ResponseEntity<List<Inventory>> getLowStockItems() {
        return ResponseEntity.ok(inventoryService.getLowStockItems());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create inventory", description = "Create new inventory entry (Admin only)")
    public ResponseEntity<Inventory> createInventory(
            @RequestParam UUID productId,
            @RequestParam Long warehouseId,
            @RequestParam Integer initialQuantity) {
        Inventory inventory = inventoryService.createInventory(productId, warehouseId, initialQuantity);
        return ResponseEntity.status(HttpStatus.CREATED).body(inventory);
    }

    @PostMapping("/restock")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Restock inventory", description = "Add stock to existing inventory (Admin/Staff only)")
    public ResponseEntity<Inventory> restockInventory(
            @RequestParam UUID productId,
            @RequestParam Long warehouseId,
            @RequestParam Integer quantity) {
        return ResponseEntity.ok(inventoryService.restockInventory(productId, warehouseId, quantity));
    }

    @PatchMapping("/reorder-levels")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update reorder levels", description = "Update reorder levels for inventory (Admin only)")
    public ResponseEntity<Inventory> updateReorderLevels(
            @RequestParam UUID productId,
            @RequestParam Long warehouseId,
            @RequestParam(required = false) Integer reorderLevel,
            @RequestParam(required = false) Integer reorderQuantity) {
        return ResponseEntity.ok(inventoryService.updateReorderLevels(productId, warehouseId, reorderLevel, reorderQuantity));
    }
}