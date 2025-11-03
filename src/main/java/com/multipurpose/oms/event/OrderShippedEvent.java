package com.multipurpose.oms.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderShippedEvent {
    private UUID orderId;
    private String orderNumber;
    private UUID shipmentId;
    private String trackingNumber;
    private String carrierName;
    private LocalDateTime estimatedDelivery;
    private LocalDateTime timestamp;
}