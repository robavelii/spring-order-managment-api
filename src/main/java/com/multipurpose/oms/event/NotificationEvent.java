package com.multipurpose.oms.event;

import com.multipurpose.oms.model.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationEvent {
    private UUID userId;
    private UUID orderId;
    private NotificationType type;
    private String templateCode;
    private String recipient;
    private Map<String, Object> templateVariables;
    private LocalDateTime timestamp;
}