package com.multipurpose.oms.repository;

import com.multipurpose.oms.model.PaymentStatus;
import com.multipurpose.oms.model.PaymentTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {
    Optional<PaymentTransaction> findByTransactionId(String transactionId);
    
    Optional<PaymentTransaction> findByIdempotencyKey(String idempotencyKey);
    
    Optional<PaymentTransaction> findByOrderId(UUID orderId);
    
    Page<PaymentTransaction> findByCustomerId(UUID customerId, Pageable pageable);
    
    Page<PaymentTransaction> findByStatus(PaymentStatus status, Pageable pageable);
    
    @Query("SELECT COUNT(p) FROM PaymentTransaction p WHERE p.status = :status")
    Long countByStatus(@Param("status") PaymentStatus status);
}
