package com.multipurpose.oms.service;

import com.multipurpose.oms.dto.OrderDto;
import com.multipurpose.oms.dto.OrderItemDto;
import com.multipurpose.oms.event.OrderPlacedEvent;
import com.multipurpose.oms.exception.ResourceNotFoundException;
import com.multipurpose.oms.model.*;
import com.multipurpose.oms.repository.OrderRepository;
import com.multipurpose.oms.repository.ProductRepository;
import com.multipurpose.oms.repository.UserRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for managing orders with event-driven architecture
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Counter ordersPlacedCounter;
    private final Counter ordersFailedCounter;
    private final Timer orderProcessingTimer;

    private static final String ORDER_PLACED_TOPIC = "order-placed";
    private static final String ORDER_PREFIX = "ORD";

    @Transactional(readOnly = true)
    public Page<OrderDto> getAllOrders(Pageable pageable) {
        log.debug("Fetching all orders with pagination: {}", pageable);
        return orderRepository.findAll(pageable).map(OrderDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<OrderDto> getOrdersByCustomer(UUID customerId, Pageable pageable) {
        log.debug("Fetching orders for customer: {}", customerId);
        return orderRepository.findByCustomerId(customerId, pageable).map(OrderDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<OrderDto> getOrdersByStatus(OrderStatus status, Pageable pageable) {
        log.debug("Fetching orders with status: {}", status);
        return orderRepository.findByStatus(status, pageable).map(OrderDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public OrderDto getOrderById(UUID id) {
        log.debug("Fetching order with id: {}", id);
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", id));
        return OrderDto.fromEntity(order);
    }

    @Transactional(readOnly = true)
    public OrderDto getOrderByOrderNumber(String orderNumber) {
        log.debug("Fetching order with order number: {}", orderNumber);
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderNumber", orderNumber));
        return OrderDto.fromEntity(order);
    }

    @Transactional
    public OrderDto createOrder(OrderDto orderDto) {
        Timer.Sample sample = Timer.start();
        log.debug("Creating new order for customer: {}", orderDto.getCustomerId());
        
        try {

        // Check for idempotency
        if (orderDto.getIdempotencyKey() != null) {
            orderRepository.findByIdempotencyKey(orderDto.getIdempotencyKey())
                    .ifPresent(existingOrder -> {
                        log.info("Order already exists with idempotency key: {}", orderDto.getIdempotencyKey());
                        throw new IllegalStateException("Order already exists with this idempotency key");
                    });
        }

        // Fetch customer
        User customer = userRepository.findById(orderDto.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", orderDto.getCustomerId()));

        // Create order
        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .customer(customer)
                .status(OrderStatus.PENDING)
                .idempotencyKey(orderDto.getIdempotencyKey())
                .notes(orderDto.getNotes())
                .taxAmount(orderDto.getTaxAmount() != null ? orderDto.getTaxAmount() : BigDecimal.ZERO)
                .shippingCost(orderDto.getShippingCost() != null ? orderDto.getShippingCost() : BigDecimal.ZERO)
                .discountAmount(orderDto.getDiscountAmount() != null ? orderDto.getDiscountAmount() : BigDecimal.ZERO)
                .build();

        // Add order items
        for (OrderItemDto itemDto : orderDto.getItems()) {
            Product product = productRepository.findById(itemDto.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "id", itemDto.getProductId()));

            OrderItem orderItem = OrderItem.builder()
                    .product(product)
                    .quantity(itemDto.getQuantity())
                    .unitPrice(product.getPrice())
                    .discountAmount(itemDto.getDiscountAmount() != null ? itemDto.getDiscountAmount() : BigDecimal.ZERO)
                    .taxAmount(itemDto.getTaxAmount() != null ? itemDto.getTaxAmount() : BigDecimal.ZERO)
                    .build();

            order.addItem(orderItem);
        }

        // Add shipping address
        if (orderDto.getShippingAddress() != null) {
            ShippingAddress shippingAddress = orderDto.getShippingAddress().toEntity();
            shippingAddress.setOrder(order);
            order.setShippingAddress(shippingAddress);
        }

        // Recalculate totals
        order.recalculateTotals();

        // Save order
        Order savedOrder = orderRepository.save(order);
        log.info("Created new order with id: {} and order number: {}", savedOrder.getId(), savedOrder.getOrderNumber());

            // Publish OrderPlacedEvent to Kafka
            publishOrderPlacedEvent(savedOrder);
            
            ordersPlacedCounter.increment();
            return OrderDto.fromEntity(savedOrder);
        } catch (Exception e) {
            ordersFailedCounter.increment();
            throw e;
        } finally {
            sample.stop(orderProcessingTimer);
        }
    }

    @Transactional
    public OrderDto updateOrderStatus(UUID orderId, OrderStatus newStatus) {
        log.debug("Updating order {} status to: {}", orderId, newStatus);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        order.updateStatus(newStatus);
        Order updatedOrder = orderRepository.save(order);

        log.info("Updated order {} status to: {}", orderId, newStatus);
        return OrderDto.fromEntity(updatedOrder);
    }

    @Transactional
    public OrderDto cancelOrder(UUID orderId) {
        log.debug("Cancelling order: {}", orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (!order.canBeCancelled()) {
            throw new IllegalStateException("Order cannot be cancelled in current status: " + order.getStatus());
        }

        order.updateStatus(OrderStatus.CANCELLED);
        Order cancelledOrder = orderRepository.save(order);

        log.info("Cancelled order: {}", orderId);
        return OrderDto.fromEntity(cancelledOrder);
    }

    /**
     * Generate unique order number
     */
    private String generateOrderNumber() {
        return ORDER_PREFIX + "-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * Publish OrderPlacedEvent to Kafka
     */
    private void publishOrderPlacedEvent(Order order) {
        try {
            List<OrderPlacedEvent.OrderItemEvent> itemEvents = order.getItems().stream()
                    .map(item -> OrderPlacedEvent.OrderItemEvent.builder()
                            .productId(item.getProduct().getId())
                            .productSku(item.getProduct().getSku())
                            .quantity(item.getQuantity())
                            .unitPrice(item.getUnitPrice())
                            .build())
                    .collect(Collectors.toList());

            OrderPlacedEvent event = OrderPlacedEvent.builder()
                    .orderId(order.getId())
                    .orderNumber(order.getOrderNumber())
                    .customerId(order.getCustomer().getId())
                    .items(itemEvents)
                    .totalAmount(order.getTotalAmount())
                    .timestamp(LocalDateTime.now())
                    .build();

            kafkaTemplate.send(ORDER_PLACED_TOPIC, order.getId().toString(), event);
            log.info("Published OrderPlacedEvent for order: {}", order.getOrderNumber());
        } catch (Exception e) {
            log.error("Failed to publish OrderPlacedEvent for order: {}", order.getOrderNumber(), e);
            // Don't fail the order creation if event publishing fails
        }
    }

    @Transactional(readOnly = true)
    public Long countOrdersByStatus(OrderStatus status) {
        return orderRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public Double getTotalRevenue(OrderStatus status, LocalDateTime startDate, LocalDateTime endDate) {
        return orderRepository.getTotalRevenueByStatusAndDateRange(status, startDate, endDate);
    }
}
