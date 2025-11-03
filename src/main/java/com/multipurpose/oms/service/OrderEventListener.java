package com.multipurpose.oms.service;

import com.multipurpose.oms.config.KafkaConfig;
import com.multipurpose.oms.event.*;
import com.multipurpose.oms.model.OrderStatus;
import com.multipurpose.oms.model.PaymentMethod;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Event listener for order-related events implementing saga pattern
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderEventListener {

    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final ShippingService shippingService;
    private final OrderService orderService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @KafkaListener(topics = KafkaConfig.ORDER_PLACED_TOPIC, groupId = "inventory-service")
    public void handleOrderPlaced(OrderPlacedEvent event) {
        log.info("Processing OrderPlacedEvent for order: {}", event.getOrderNumber());
        
        try {
            // Step 1: Reserve inventory for all items
            boolean allItemsReserved = true;
            for (OrderPlacedEvent.OrderItemEvent item : event.getItems()) {
                boolean reserved = inventoryService.reserveInventory(
                    item.getProductId(), 1L, item.getQuantity());
                if (!reserved) {
                    allItemsReserved = false;
                    break;
                }
            }

            if (allItemsReserved) {
                // Publish inventory reserved event
                InventoryReservedEvent inventoryEvent = InventoryReservedEvent.builder()
                    .orderId(event.getOrderId())
                    .orderNumber(event.getOrderNumber())
                    .customerId(event.getCustomerId())
                    .items(event.getItems())
                    .timestamp(LocalDateTime.now())
                    .build();
                
                kafkaTemplate.send(KafkaConfig.INVENTORY_RESERVED_TOPIC, 
                    event.getOrderId().toString(), inventoryEvent);
                log.info("Published InventoryReservedEvent for order: {}", event.getOrderNumber());
            } else {
                // Publish inventory failed event
                InventoryFailedEvent failedEvent = InventoryFailedEvent.builder()
                    .orderId(event.getOrderId())
                    .orderNumber(event.getOrderNumber())
                    .reason("Insufficient inventory")
                    .timestamp(LocalDateTime.now())
                    .build();
                
                kafkaTemplate.send(KafkaConfig.INVENTORY_FAILED_TOPIC, 
                    event.getOrderId().toString(), failedEvent);
                log.warn("Published InventoryFailedEvent for order: {}", event.getOrderNumber());
            }
        } catch (Exception e) {
            log.error("Error processing OrderPlacedEvent for order: {}", event.getOrderNumber(), e);
        }
    }

    @KafkaListener(topics = KafkaConfig.INVENTORY_RESERVED_TOPIC, groupId = "payment-service")
    public void handleInventoryReserved(InventoryReservedEvent event) {
        log.info("Processing InventoryReservedEvent for order: {}", event.getOrderNumber());
        
        try {
            // Step 2: Process payment
            var payment = paymentService.processPayment(
                event.getOrderId(),
                event.getCustomerId(),
                event.getItems().stream()
                    .map(item -> item.getUnitPrice().multiply(java.math.BigDecimal.valueOf(item.getQuantity())))
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add),
                PaymentMethod.CREDIT_CARD,
                null
            );

            if (payment.getStatus().name().equals("SUCCESS")) {
                PaymentSuccessfulEvent paymentEvent = PaymentSuccessfulEvent.builder()
                    .orderId(event.getOrderId())
                    .paymentId(payment.getId())
                    .transactionId(payment.getTransactionId())
                    .amount(payment.getAmount())
                    .currency(payment.getCurrency())
                    .timestamp(LocalDateTime.now())
                    .build();
                
                kafkaTemplate.send(KafkaConfig.PAYMENT_SUCCESSFUL_TOPIC, 
                    event.getOrderId().toString(), paymentEvent);
                log.info("Published PaymentSuccessfulEvent for order: {}", event.getOrderNumber());
            } else {
                PaymentFailedEvent failedEvent = PaymentFailedEvent.builder()
                    .orderId(event.getOrderId())
                    .paymentId(payment.getId())
                    .transactionId(payment.getTransactionId())
                    .amount(payment.getAmount())
                    .failureReason(payment.getFailureReason())
                    .timestamp(LocalDateTime.now())
                    .build();
                
                kafkaTemplate.send(KafkaConfig.PAYMENT_FAILED_TOPIC, 
                    event.getOrderId().toString(), failedEvent);
                log.warn("Published PaymentFailedEvent for order: {}", event.getOrderNumber());
            }
        } catch (Exception e) {
            log.error("Error processing InventoryReservedEvent for order: {}", event.getOrderNumber(), e);
        }
    }

    @KafkaListener(topics = KafkaConfig.PAYMENT_SUCCESSFUL_TOPIC, groupId = "order-service")
    public void handlePaymentSuccessful(PaymentSuccessfulEvent event) {
        log.info("Processing PaymentSuccessfulEvent for order: {}", event.getOrderId());
        
        try {
            // Step 3: Update order status to PAID
            orderService.updateOrderStatus(event.getOrderId(), OrderStatus.PAID);
            
            // Trigger shipping
            var shipment = shippingService.createShipment(
                event.getOrderId(), "FedEx", java.math.BigDecimal.valueOf(2.5));
            
            OrderShippedEvent shippedEvent = OrderShippedEvent.builder()
                .orderId(event.getOrderId())
                .shipmentId(shipment.getId())
                .trackingNumber(shipment.getTrackingNumber())
                .carrierName(shipment.getCarrierName())
                .estimatedDelivery(shipment.getEstimatedDeliveryDate())
                .timestamp(LocalDateTime.now())
                .build();
            
            kafkaTemplate.send(KafkaConfig.ORDER_SHIPPED_TOPIC, 
                event.getOrderId().toString(), shippedEvent);
            log.info("Published OrderShippedEvent for order: {}", event.getOrderId());
        } catch (Exception e) {
            log.error("Error processing PaymentSuccessfulEvent for order: {}", event.getOrderId(), e);
        }
    }

    @KafkaListener(topics = KafkaConfig.PAYMENT_FAILED_TOPIC, groupId = "order-service")
    public void handlePaymentFailed(PaymentFailedEvent event) {
        log.info("Processing PaymentFailedEvent for order: {}", event.getOrderId());
        
        try {
            // Compensating transaction: Release inventory reservations
            var order = orderService.getOrderById(event.getOrderId());
            for (var item : order.getItems()) {
                inventoryService.releaseReservation(
                    item.getProductId(), 1L, item.getQuantity());
            }
            
            // Update order status to FAILED
            orderService.updateOrderStatus(event.getOrderId(), OrderStatus.FAILED);
            log.info("Compensated failed payment for order: {}", event.getOrderId());
        } catch (Exception e) {
            log.error("Error processing PaymentFailedEvent for order: {}", event.getOrderId(), e);
        }
    }

    @KafkaListener(topics = KafkaConfig.INVENTORY_FAILED_TOPIC, groupId = "order-service")
    public void handleInventoryFailed(InventoryFailedEvent event) {
        log.info("Processing InventoryFailedEvent for order: {}", event.getOrderNumber());
        
        try {
            // Update order status to FAILED
            orderService.updateOrderStatus(event.getOrderId(), OrderStatus.FAILED);
            log.info("Updated order status to FAILED for order: {}", event.getOrderNumber());
        } catch (Exception e) {
            log.error("Error processing InventoryFailedEvent for order: {}", event.getOrderNumber(), e);
        }
    }
}