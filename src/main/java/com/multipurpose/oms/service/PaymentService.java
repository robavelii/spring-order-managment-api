package com.multipurpose.oms.service;

import com.multipurpose.oms.exception.ResourceNotFoundException;
import com.multipurpose.oms.model.PaymentMethod;
import com.multipurpose.oms.model.PaymentStatus;
import com.multipurpose.oms.model.PaymentTransaction;
import com.multipurpose.oms.repository.PaymentTransactionRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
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
 * Service for processing payments (mock implementation)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final CircuitBreaker paymentGatewayCircuitBreaker;
    private final Counter paymentsSuccessfulCounter;
    private final Counter paymentsFailedCounter;
    private final Timer paymentProcessingTimer;

    @Transactional(readOnly = true)
    public Page<PaymentTransaction> getAllPayments(Pageable pageable) {
        log.debug("Fetching all payments");
        return paymentTransactionRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public PaymentTransaction getPaymentById(UUID id) {
        log.debug("Fetching payment with id: {}", id);
        return paymentTransactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PaymentTransaction", "id", id));
    }

    @Transactional(readOnly = true)
    public PaymentTransaction getPaymentByOrderId(UUID orderId) {
        log.debug("Fetching payment for order: {}", orderId);
        return paymentTransactionRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("PaymentTransaction", "orderId", orderId));
    }

    @Transactional(readOnly = true)
    public Page<PaymentTransaction> getPaymentsByCustomer(UUID customerId, Pageable pageable) {
        log.debug("Fetching payments for customer: {}", customerId);
        return paymentTransactionRepository.findByCustomerId(customerId, pageable);
    }

    @Transactional
    public PaymentTransaction processPayment(UUID orderId, UUID customerId, BigDecimal amount,
                                             PaymentMethod paymentMethod, String idempotencyKey) {
        log.debug("Processing payment for order: {} with amount: {}", orderId, amount);

        // Check for idempotency
        if (idempotencyKey != null) {
            return paymentTransactionRepository.findByIdempotencyKey(idempotencyKey)
                    .orElseGet(() -> createPaymentTransaction(orderId, customerId, amount, paymentMethod, idempotencyKey));
        }

        return createPaymentTransaction(orderId, customerId, amount, paymentMethod, idempotencyKey);
    }

    private PaymentTransaction createPaymentTransaction(UUID orderId, UUID customerId, BigDecimal amount,
                                                       PaymentMethod paymentMethod, String idempotencyKey) {
        PaymentTransaction payment = PaymentTransaction.builder()
                .transactionId(generateTransactionId())
                .orderId(orderId)
                .customerId(customerId)
                .amount(amount)
                .currency("USD")
                .paymentMethod(paymentMethod)
                .status(PaymentStatus.PENDING)
                .gatewayName("MockGateway")
                .idempotencyKey(idempotencyKey)
                .build();

        PaymentTransaction savedPayment = paymentTransactionRepository.save(payment);
        log.info("Created payment transaction with id: {}", savedPayment.getId());

        // Simulate payment processing (in real scenario, this would call external gateway)
        simulatePaymentProcessing(savedPayment);

        return savedPayment;
    }

    private void simulatePaymentProcessing(PaymentTransaction payment) {
        Timer.Sample sample = Timer.start();
        try {
            paymentGatewayCircuitBreaker.executeSupplier(() -> {
                try {
                    // Simulate processing delay
                    Thread.sleep(100);

                    // Mock payment success (90% success rate)
                    boolean success = Math.random() < 0.9;

                    if (success) {
                        payment.setStatus(PaymentStatus.SUCCESS);
                        payment.setProcessedAt(LocalDateTime.now());
                        payment.setGatewayResponse("Payment processed successfully");
                        log.info("Payment successful for transaction: {}", payment.getTransactionId());
                        paymentsSuccessfulCounter.increment();
                    } else {
                        throw new RuntimeException("Payment declined by gateway");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Payment processing interrupted", e);
                }
                return null;
            });
        } catch (Exception e) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Payment gateway error: " + e.getMessage());
            payment.setGatewayResponse("Payment declined by gateway");
            log.warn("Payment failed for transaction: {}", payment.getTransactionId());
            paymentsFailedCounter.increment();
        } finally {
            sample.stop(paymentProcessingTimer);
            paymentTransactionRepository.save(payment);
        }
    }

    @Transactional
    public PaymentTransaction refundPayment(UUID paymentId) {
        log.debug("Processing refund for payment: {}", paymentId);

        PaymentTransaction payment = paymentTransactionRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("PaymentTransaction", "id", paymentId));

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new IllegalStateException("Can only refund successful payments");
        }

        // Create refund transaction
        PaymentTransaction refund = PaymentTransaction.builder()
                .transactionId(generateTransactionId())
                .orderId(payment.getOrderId())
                .customerId(payment.getCustomerId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .paymentMethod(payment.getPaymentMethod())
                .status(PaymentStatus.REFUNDED)
                .gatewayName(payment.getGatewayName())
                .refundTransactionId(payment.getId())
                .processedAt(LocalDateTime.now())
                .refundedAt(LocalDateTime.now())
                .build();

        PaymentTransaction savedRefund = paymentTransactionRepository.save(refund);

        // Update original payment
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundedAt(LocalDateTime.now());
        paymentTransactionRepository.save(payment);

        log.info("Refund processed for payment: {}", paymentId);
        return savedRefund;
    }

    private String generateTransactionId() {
        return "TXN-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    @Transactional(readOnly = true)
    public Long countPaymentsByStatus(PaymentStatus status) {
        return paymentTransactionRepository.countByStatus(status);
    }
}
