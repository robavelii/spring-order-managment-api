package com.multipurpose.oms.service;

import com.multipurpose.oms.config.KafkaConfig;
import com.multipurpose.oms.event.*;
import com.multipurpose.oms.model.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Event listener for sending notifications based on order events
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;
    private final UserService userService;

    @KafkaListener(topics = KafkaConfig.ORDER_PLACED_TOPIC, groupId = "notification-service")
    public void handleOrderPlaced(OrderPlacedEvent event) {
        log.info("Sending order placed notification for order: {}", event.getOrderNumber());
        
        try {
            var user = userService.getUserById(event.getCustomerId());
            
            Map<String, Object> variables = new HashMap<>();
            variables.put("customerName", user.getFirstName() + " " + user.getLastName());
            variables.put("orderNumber", event.getOrderNumber());
            variables.put("totalAmount", event.getTotalAmount());
            
            NotificationEvent notificationEvent = NotificationEvent.builder()
                .userId(event.getCustomerId())
                .orderId(event.getOrderId())
                .type(NotificationType.EMAIL)
                .templateCode("ORDER_PLACED")
                .recipient(user.getEmail())
                .templateVariables(variables)
                .timestamp(LocalDateTime.now())
                .build();
            
            notificationService.sendNotification(notificationEvent);
        } catch (Exception e) {
            log.error("Error sending order placed notification for order: {}", event.getOrderNumber(), e);
        }
    }

    @KafkaListener(topics = KafkaConfig.ORDER_SHIPPED_TOPIC, groupId = "notification-service")
    public void handleOrderShipped(OrderShippedEvent event) {
        log.info("Sending order shipped notification for order: {}", event.getOrderNumber());
        
        try {
            var order = orderService.getOrderById(event.getOrderId());
            var user = userService.getUserById(order.getCustomerId());
            
            Map<String, Object> variables = new HashMap<>();
            variables.put("customerName", user.getFirstName() + " " + user.getLastName());
            variables.put("orderNumber", event.getOrderNumber());
            variables.put("trackingNumber", event.getTrackingNumber());
            variables.put("estimatedDelivery", event.getEstimatedDelivery());
            
            NotificationEvent notificationEvent = NotificationEvent.builder()
                .userId(order.getCustomerId())
                .orderId(event.getOrderId())
                .type(NotificationType.EMAIL)
                .templateCode("ORDER_SHIPPED")
                .recipient(user.getEmail())
                .templateVariables(variables)
                .timestamp(LocalDateTime.now())
                .build();
            
            notificationService.sendNotification(notificationEvent);
        } catch (Exception e) {
            log.error("Error sending order shipped notification for order: {}", event.getOrderNumber(), e);
        }
    }

    @KafkaListener(topics = KafkaConfig.PAYMENT_FAILED_TOPIC, groupId = "notification-service")
    public void handlePaymentFailed(PaymentFailedEvent event) {
        log.info("Sending payment failed notification for order: {}", event.getOrderId());
        
        try {
            var order = orderService.getOrderById(event.getOrderId());
            var user = userService.getUserById(order.getCustomerId());
            
            Map<String, Object> variables = new HashMap<>();
            variables.put("customerName", user.getFirstName() + " " + user.getLastName());
            variables.put("orderNumber", order.getOrderNumber());
            variables.put("failureReason", event.getFailureReason());
            
            NotificationEvent notificationEvent = NotificationEvent.builder()
                .userId(order.getCustomerId())
                .orderId(event.getOrderId())
                .type(NotificationType.EMAIL)
                .templateCode("PAYMENT_FAILED")
                .recipient(user.getEmail())
                .templateVariables(variables)
                .timestamp(LocalDateTime.now())
                .build();
            
            notificationService.sendNotification(notificationEvent);
        } catch (Exception e) {
            log.error("Error sending payment failed notification for order: {}", event.getOrderId(), e);
        }
    }

    private final OrderService orderService;
}