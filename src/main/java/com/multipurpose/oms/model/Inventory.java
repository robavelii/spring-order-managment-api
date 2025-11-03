package com.multipurpose.oms.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Inventory entity for tracking stock levels across warehouses
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "inventory", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "warehouse_id"}),
       indexes = {
           @Index(name = "idx_inventory_product", columnList = "product_id"),
           @Index(name = "idx_inventory_warehouse", columnList = "warehouse_id")
       })
public class Inventory {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;
    
    @Column(nullable = false)
    private Integer quantity = 0;
    
    @Column(name = "reserved_quantity", nullable = false)
    private Integer reservedQuantity = 0;
    
    @Column(name = "available_quantity", nullable = false)
    private Integer availableQuantity = 0;
    
    @Column(name = "reorder_level")
    private Integer reorderLevel = 10;
    
    @Column(name = "reorder_quantity")
    private Integer reorderQuantity = 50;
    
    @Version
    private Long version; // For optimistic locking to prevent race conditions
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "last_restocked_at")
    private LocalDateTime lastRestockedAt;
    
    /**
     * Calculate available quantity (total - reserved)
     */
    @PrePersist
    @PreUpdate
    public void calculateAvailableQuantity() {
        this.availableQuantity = this.quantity - this.reservedQuantity;
    }
    
    /**
     * Check if inventory needs reordering
     */
    public boolean needsReorder() {
        return this.availableQuantity <= this.reorderLevel;
    }
    
    /**
     * Reserve inventory for an order
     */
    public boolean reserve(int quantityToReserve) {
        if (this.availableQuantity >= quantityToReserve) {
            this.reservedQuantity += quantityToReserve;
            this.availableQuantity -= quantityToReserve;
            return true;
        }
        return false;
    }
    
    /**
     * Release reserved inventory (e.g., when order is cancelled)
     */
    public void releaseReservation(int quantityToRelease) {
        this.reservedQuantity -= quantityToRelease;
        this.availableQuantity += quantityToRelease;
    }
    
    /**
     * Confirm reservation and reduce actual quantity (e.g., when order is shipped)
     */
    public void confirmReservation(int quantityToConfirm) {
        this.quantity -= quantityToConfirm;
        this.reservedQuantity -= quantityToConfirm;
    }
}
