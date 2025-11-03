package com.multipurpose.oms.service;

import com.multipurpose.oms.exception.ResourceNotFoundException;
import com.multipurpose.oms.model.Inventory;
import com.multipurpose.oms.model.Product;
import com.multipurpose.oms.model.Warehouse;
import com.multipurpose.oms.repository.InventoryRepository;
import com.multipurpose.oms.repository.ProductRepository;
import com.multipurpose.oms.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Service for managing inventory with optimistic locking and retry logic
 */
@Slf4j
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;

    @Transactional(readOnly = true)
    public List<Inventory> getAllInventory() {
        log.debug("Fetching all inventory");
        return inventoryRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Inventory> getInventoryByProduct(UUID productId) {
        log.debug("Fetching inventory for product: {}", productId);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
        return inventoryRepository.findByProduct(product);
    }

    @Transactional(readOnly = true)
    public Inventory getInventoryByProductAndWarehouse(UUID productId, Long warehouseId) {
        log.debug("Fetching inventory for product: {} in warehouse: {}", productId, warehouseId);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse", "id", warehouseId));
        
        return inventoryRepository.findByProductAndWarehouse(product, warehouse)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", 
                    "productId and warehouseId", productId + " and " + warehouseId));
    }

    @Transactional(readOnly = true)
    public Integer getTotalAvailableQuantity(UUID productId) {
        log.debug("Getting total available quantity for product: {}", productId);
        Integer total = inventoryRepository.getTotalAvailableQuantityForProduct(productId);
        return total != null ? total : 0;
    }

    @Transactional(readOnly = true)
    public List<Inventory> getLowStockItems() {
        log.debug("Fetching low stock items");
        return inventoryRepository.findLowStockItems();
    }

    @Transactional
    public Inventory createInventory(UUID productId, Long warehouseId, Integer initialQuantity) {
        log.debug("Creating inventory for product: {} in warehouse: {} with quantity: {}", 
                productId, warehouseId, initialQuantity);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse", "id", warehouseId));

        // Check if inventory already exists
        if (inventoryRepository.findByProductAndWarehouse(product, warehouse).isPresent()) {
            throw new IllegalStateException("Inventory already exists for this product and warehouse");
        }

        Inventory inventory = Inventory.builder()
                .product(product)
                .warehouse(warehouse)
                .quantity(initialQuantity)
                .reservedQuantity(0)
                .availableQuantity(initialQuantity)
                .reorderLevel(10)
                .reorderQuantity(50)
                .lastRestockedAt(LocalDateTime.now())
                .build();

        Inventory savedInventory = inventoryRepository.save(inventory);
        log.info("Created inventory with id: {}", savedInventory.getId());
        return savedInventory;
    }

    @Transactional
    @Retryable(
        value = {ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public boolean reserveInventory(UUID productId, Long warehouseId, Integer quantity) {
        log.debug("Attempting to reserve {} units of product: {} from warehouse: {}", 
                quantity, productId, warehouseId);

        Inventory inventory = inventoryRepository.findByProductIdAndWarehouseIdWithLock(productId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", 
                    "productId and warehouseId", productId + " and " + warehouseId));

        if (inventory.reserve(quantity)) {
            inventoryRepository.save(inventory);
            log.info("Successfully reserved {} units of product: {}", quantity, productId);
            return true;
        } else {
            log.warn("Insufficient inventory for product: {}. Available: {}, Requested: {}", 
                    productId, inventory.getAvailableQuantity(), quantity);
            return false;
        }
    }

    @Transactional
    @Retryable(
        value = {ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public void releaseReservation(UUID productId, Long warehouseId, Integer quantity) {
        log.debug("Releasing reservation of {} units for product: {} in warehouse: {}", 
                quantity, productId, warehouseId);

        Inventory inventory = inventoryRepository.findByProductIdAndWarehouseIdWithLock(productId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", 
                    "productId and warehouseId", productId + " and " + warehouseId));

        inventory.releaseReservation(quantity);
        inventoryRepository.save(inventory);
        log.info("Released reservation of {} units for product: {}", quantity, productId);
    }

    @Transactional
    @Retryable(
        value = {ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public void confirmReservation(UUID productId, Long warehouseId, Integer quantity) {
        log.debug("Confirming reservation of {} units for product: {} in warehouse: {}", 
                quantity, productId, warehouseId);

        Inventory inventory = inventoryRepository.findByProductIdAndWarehouseIdWithLock(productId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", 
                    "productId and warehouseId", productId + " and " + warehouseId));

        inventory.confirmReservation(quantity);
        inventoryRepository.save(inventory);
        log.info("Confirmed reservation of {} units for product: {}", quantity, productId);
    }

    @Transactional
    @Retryable(
        value = {ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public Inventory restockInventory(UUID productId, Long warehouseId, Integer quantity) {
        log.debug("Restocking {} units of product: {} in warehouse: {}", 
                quantity, productId, warehouseId);

        Inventory inventory = inventoryRepository.findByProductIdAndWarehouseIdWithLock(productId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", 
                    "productId and warehouseId", productId + " and " + warehouseId));

        inventory.setQuantity(inventory.getQuantity() + quantity);
        inventory.setAvailableQuantity(inventory.getQuantity() - inventory.getReservedQuantity());
        inventory.setLastRestockedAt(LocalDateTime.now());

        Inventory updatedInventory = inventoryRepository.save(inventory);
        log.info("Restocked {} units for product: {}. New quantity: {}", 
                quantity, productId, updatedInventory.getQuantity());
        return updatedInventory;
    }

    @Transactional
    public Inventory updateReorderLevels(UUID productId, Long warehouseId, 
                                        Integer reorderLevel, Integer reorderQuantity) {
        log.debug("Updating reorder levels for product: {} in warehouse: {}", productId, warehouseId);

        Inventory inventory = inventoryRepository.findByProductIdAndWarehouseIdWithLock(productId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", 
                    "productId and warehouseId", productId + " and " + warehouseId));

        if (reorderLevel != null) {
            inventory.setReorderLevel(reorderLevel);
        }
        if (reorderQuantity != null) {
            inventory.setReorderQuantity(reorderQuantity);
        }

        Inventory updatedInventory = inventoryRepository.save(inventory);
        log.info("Updated reorder levels for product: {}", productId);
        return updatedInventory;
    }
}
