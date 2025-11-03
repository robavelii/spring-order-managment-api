package com.multipurpose.oms.controller;

import com.multipurpose.oms.model.Shipment;
import com.multipurpose.oms.model.ShipmentStatus;
import com.multipurpose.oms.service.ShippingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shipments")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Shipments", description = "Shipping management API")
public class ShippingController {

    private final ShippingService shippingService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Get all shipments", description = "Retrieve all shipments (Admin/Staff only)")
    public ResponseEntity<Page<Shipment>> getAllShipments(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(shippingService.getAllShipments(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF', 'CUSTOMER')")
    @Operation(summary = "Get shipment by ID", description = "Retrieve a specific shipment by its ID")
    public ResponseEntity<Shipment> getShipmentById(@PathVariable UUID id) {
        return ResponseEntity.ok(shippingService.getShipmentById(id));
    }

    @GetMapping("/order/{orderId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF', 'CUSTOMER')")
    @Operation(summary = "Get shipment by order ID", description = "Retrieve shipment for a specific order")
    public ResponseEntity<Shipment> getShipmentByOrderId(@PathVariable UUID orderId) {
        return ResponseEntity.ok(shippingService.getShipmentByOrderId(orderId));
    }

    @GetMapping("/tracking/{trackingNumber}")
    @Operation(summary = "Track shipment", description = "Track a shipment by tracking number (public endpoint)")
    public ResponseEntity<Shipment> trackShipment(@PathVariable String trackingNumber) {
        return ResponseEntity.ok(shippingService.getShipmentByTrackingNumber(trackingNumber));
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Get shipments by status", description = "Retrieve shipments filtered by status (Admin/Staff only)")
    public ResponseEntity<Page<Shipment>> getShipmentsByStatus(
            @PathVariable ShipmentStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(shippingService.getShipmentsByStatus(status, pageable));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Update shipment status", description = "Update the status of a shipment (Admin/Staff only)")
    public ResponseEntity<Shipment> updateShipmentStatus(
            @PathVariable UUID id,
            @RequestParam ShipmentStatus status,
            @RequestParam(required = false, defaultValue = "Warehouse") String location) {
        return ResponseEntity.ok(shippingService.updateShipmentStatus(id, status, location));
    }
}