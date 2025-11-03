package com.multipurpose.oms.model;

/**
 * Order status enum representing the lifecycle of an order
 */
public enum OrderStatus {
    PENDING,            // Order created, awaiting inventory check
    INVENTORY_RESERVED, // Inventory reserved, awaiting payment
    PAYMENT_PROCESSING, // Payment is being processed
    PAID,              // Payment successful, ready for shipping
    PROCESSING,        // Order is being prepared for shipment
    SHIPPED,           // Order has been shipped
    DELIVERED,         // Order delivered to customer
    CANCELLED,         // Order cancelled
    FAILED,            // Order failed (inventory or payment issue)
    REFUNDED           // Order refunded
}
