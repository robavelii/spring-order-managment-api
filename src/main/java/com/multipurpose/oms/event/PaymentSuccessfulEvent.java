package com.multipurpose.oms.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentSuccessfulEvent {
    private UUID orderId;
    private UUID paymentId;
    private String transactionId;
    private BigDecimal amount;
    private String currency;
    private LocalDateTime timestamp;
}