package com.multipurpose.oms.repository;

import com.multipurpose.oms.model.NotificationLog;
import com.multipurpose.oms.model.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationLogRepository extends JpaRepository<NotificationLog, UUID> {
    Page<NotificationLog> findByUserId(UUID userId, Pageable pageable);
    
    Page<NotificationLog> findByOrderId(UUID orderId, Pageable pageable);
    
    Page<NotificationLog> findByStatus(NotificationStatus status, Pageable pageable);
    
    List<NotificationLog> findByStatusAndRetryCountLessThan(NotificationStatus status, Integer maxRetries);
}
