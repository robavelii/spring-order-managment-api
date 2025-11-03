package com.multipurpose.oms.model;

/**
 * Shipment status enum
 */
public enum ShipmentStatus {
    PENDING,            // Shipment created, awaiting processing
    LABEL_GENERATED,    // Shipping label generated
    PICKED_UP,          // Package picked up by carrier
    IN_TRANSIT,         // Package in transit
    OUT_FOR_DELIVERY,   // Package out for delivery
    DELIVERED,          // Package delivered
    FAILED_DELIVERY,    // Delivery attempt failed
    RETURNED,           // Package returned to sender
    CANCELLED           // Shipment cancelled
}
