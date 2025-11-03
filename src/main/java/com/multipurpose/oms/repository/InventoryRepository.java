package com.multipurpose.oms.repository;

import com.multipurpose.oms.model.Inventory;
import com.multipurpose.oms.model.Product;
import com.multipurpose.oms.model.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    
    Optional<Inventory> findByProductAndWarehouse(Product product, Warehouse warehouse);
    
    @Lock(LockModeType.OPTIMISTIC)
    @Query("SELECT i FROM Inventory i WHERE i.product.id = :productId AND i.warehouse.id = :warehouseId")
    Optional<Inventory> findByProductIdAndWarehouseIdWithLock(
        @Param("productId") UUID productId, 
        @Param("warehouseId") Long warehouseId
    );
    
    List<Inventory> findByProduct(Product product);
    
    List<Inventory> findByWarehouse(Warehouse warehouse);
    
    @Query("SELECT i FROM Inventory i WHERE i.availableQuantity <= i.reorderLevel")
    List<Inventory> findLowStockItems();
    
    @Query("SELECT SUM(i.availableQuantity) FROM Inventory i WHERE i.product.id = :productId")
    Integer getTotalAvailableQuantityForProduct(@Param("productId") UUID productId);
    
    @Query("SELECT i FROM Inventory i WHERE i.product.id = :productId AND i.availableQuantity >= :quantity")
    List<Inventory> findAvailableInventoryForProduct(
        @Param("productId") UUID productId, 
        @Param("quantity") Integer quantity
    );
}
