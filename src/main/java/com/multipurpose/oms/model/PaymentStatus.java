package com.multipurpose.oms.model;

/**
 * Payment status enum
 */
public enum PaymentStatus {
    PENDING,        // Payment initiated
    PROCESSING,     // Payment being processed
    SUCCESS,        // Payment successful
    FAILED,         // Payment failed
    REFUNDED,       // Payment refunded
    CANCELLED       // Payment cancelled
}
