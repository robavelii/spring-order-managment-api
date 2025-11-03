package com.multipurpose.oms.service;

import com.multipurpose.oms.exception.ResourceNotFoundException;
import com.multipurpose.oms.model.Shipment;
import com.multipurpose.oms.model.ShipmentStatus;
import com.multipurpose.oms.model.TrackingInfo;
import com.multipurpose.oms.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Service for managing shipments
 */
@Slf4j
@Slf4j
@Service
@RequiredArgsConstructor
public class ShippingService {

    private final ShipmentRepository shipmentRepository;

    @Transactional(readOnly = true)
    public Page<Shipment> getAllShipments(Pageable pageable) {
        log.debug("Fetching all shipments");
        return shipmentRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Shipment getShipmentById(UUID id) {
        log.debug("Fetching shipment with id: {}", id);
        return shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment", "id", id));
    }

    @Transactional(readOnly = true)
    public Shipment getShipmentByOrderId(UUID orderId) {
        log.debug("Fetching shipment for order: {}", orderId);
        return shipmentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment", "orderId", orderId));
    }

    @Transactional(readOnly = true)
    public Shipment getShipmentByTrackingNumber(String trackingNumber) {
        log.debug("Fetching shipment with tracking number: {}", trackingNumber);
        return shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment", "trackingNumber", trackingNumber));
    }

    @Transactional(readOnly = true)
    public Page<Shipment> getShipmentsByStatus(ShipmentStatus status, Pageable pageable) {
        log.debug("Fetching shipments with status: {}", status);
        return shipmentRepository.findByStatus(status, pageable);
    }

    @Transactional
    public Shipment createShipment(UUID orderId, String carrierName, BigDecimal weight) {
        log.debug("Creating shipment for order: {}", orderId);

        Shipment shipment = Shipment.builder()
                .orderId(orderId)
                .trackingNumber(generateTrackingNumber())
                .carrierName(carrierName)
                .serviceType("Standard")
                .status(ShipmentStatus.PENDING)
                .weight(weight)
                .shippingCost(calculateShippingCost(weight))
                .estimatedDeliveryDate(LocalDateTime.now().plusDays(5))
                .build();

        Shipment savedShipment = shipmentRepository.save(shipment);
        log.info("Created shipment with id: {} and tracking number: {}", 
                savedShipment.getId(), savedShipment.getTrackingNumber());

        // Add initial tracking info
        addTrackingInfo(savedShipment, ShipmentStatus.PENDING, "Shipment created", "Warehouse");

        return savedShipment;
    }

    @Transactional
    public Shipment updateShipmentStatus(UUID shipmentId, ShipmentStatus newStatus, String location) {
        log.debug("Updating shipment {} status to: {}", shipmentId, newStatus);

        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment", "id", shipmentId));

        shipment.setStatus(newStatus);

        if (newStatus == ShipmentStatus.PICKED_UP) {
            shipment.setShippedAt(LocalDateTime.now());
        } else if (newStatus == ShipmentStatus.DELIVERED) {
            shipment.setActualDeliveryDate(LocalDateTime.now());
        }

        Shipment updatedShipment = shipmentRepository.save(shipment);

        // Add tracking info
        String description = getStatusDescription(newStatus);
        addTrackingInfo(updatedShipment, newStatus, description, location);

        log.info("Updated shipment {} status to: {}", shipmentId, newStatus);
        return updatedShipment;
    }

    @Transactional
    public void addTrackingInfo(Shipment shipment, ShipmentStatus status, String description, String location) {
        TrackingInfo trackingInfo = TrackingInfo.builder()
                .shipment(shipment)
                .status(status)
                .description(description)
                .location(location)
                .eventTime(LocalDateTime.now())
                .build();

        shipment.addTrackingInfo(trackingInfo);
        shipmentRepository.save(shipment);
        log.debug("Added tracking info for shipment: {}", shipment.getId());
    }

    private String generateTrackingNumber() {
        return "TRK-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private BigDecimal calculateShippingCost(BigDecimal weight) {
        // Simple calculation: $5 base + $2 per kg
        BigDecimal baseCost = new BigDecimal("5.00");
        BigDecimal perKgCost = new BigDecimal("2.00");
        return baseCost.add(weight.multiply(perKgCost));
    }

    private String getStatusDescription(ShipmentStatus status) {
        return switch (status) {
            case PENDING -> "Shipment created and awaiting processing";
            case LABEL_GENERATED -> "Shipping label generated";
            case PICKED_UP -> "Package picked up by carrier";
            case IN_TRANSIT -> "Package in transit";
            case OUT_FOR_DELIVERY -> "Package out for delivery";
            case DELIVERED -> "Package delivered successfully";
            case FAILED_DELIVERY -> "Delivery attempt failed";
            case RETURNED -> "Package returned to sender";
            case CANCELLED -> "Shipment cancelled";
        };
    }
}
