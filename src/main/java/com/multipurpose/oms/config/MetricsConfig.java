package com.multipurpose.oms.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Custom business metrics configuration
 */
@Configuration
@RequiredArgsConstructor
public class MetricsConfig {

    private final MeterRegistry meterRegistry;

    @Bean
    public Counter ordersPlacedCounter() {
        return Counter.builder("orders.placed.total")
                .description("Total number of orders placed")
                .register(meterRegistry);
    }

    @Bean
    public Counter ordersFailedCounter() {
        return Counter.builder("orders.failed.total")
                .description("Total number of failed orders")
                .register(meterRegistry);
    }

    @Bean
    public Counter paymentsSuccessfulCounter() {
        return Counter.builder("payments.successful.total")
                .description("Total number of successful payments")
                .register(meterRegistry);
    }

    @Bean
    public Counter paymentsFailedCounter() {
        return Counter.builder("payments.failed.total")
                .description("Total number of failed payments")
                .register(meterRegistry);
    }

    @Bean
    public Counter inventoryReservedCounter() {
        return Counter.builder("inventory.reserved.total")
                .description("Total number of inventory reservations")
                .register(meterRegistry);
    }

    @Bean
    public Counter shipmentsCreatedCounter() {
        return Counter.builder("shipments.created.total")
                .description("Total number of shipments created")
                .register(meterRegistry);
    }

    @Bean
    public Counter notificationsSentCounter() {
        return Counter.builder("notifications.sent.total")
                .description("Total number of notifications sent")
                .register(meterRegistry);
    }

    @Bean
    public Timer orderProcessingTimer() {
        return Timer.builder("order.processing.duration")
                .description("Time taken to process orders")
                .register(meterRegistry);
    }

    @Bean
    public Timer paymentProcessingTimer() {
        return Timer.builder("payment.processing.duration")
                .description("Time taken to process payments")
                .register(meterRegistry);
    }
}