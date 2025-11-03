package com.multipurpose.oms.repository;

import com.multipurpose.oms.model.NotificationTemplate;
import com.multipurpose.oms.model.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, Long> {
    Optional<NotificationTemplate> findByCode(String code);
    
    List<NotificationTemplate> findByType(NotificationType type);
    
    List<NotificationTemplate> findByActiveTrue();
}
