package com.multipurpose.oms.service;

import com.multipurpose.oms.event.NotificationEvent;
import com.multipurpose.oms.exception.ResourceNotFoundException;
import com.multipurpose.oms.model.*;
import com.multipurpose.oms.repository.NotificationLogRepository;
import com.multipurpose.oms.repository.NotificationTemplateRepository;
import com.multipurpose.oms.repository.UserRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.Counter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for sending notifications
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationLogRepository notificationLogRepository;
    private final NotificationTemplateRepository notificationTemplateRepository;
    private final UserRepository userRepository;
    private final CircuitBreaker notificationServiceCircuitBreaker;
    private final Counter notificationsSentCounter;

    private static final int MAX_RETRIES = 3;

    @Transactional(readOnly = true)
    public Page<NotificationLog> getNotificationsByUser(UUID userId, Pageable pageable) {
        log.debug("Fetching notifications for user: {}", userId);
        return notificationLogRepository.findByUserId(userId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<NotificationLog> getNotificationsByOrder(UUID orderId, Pageable pageable) {
        log.debug("Fetching notifications for order: {}", orderId);
        return notificationLogRepository.findByOrderId(orderId, pageable);
    }

    @Transactional
    public NotificationLog sendNotification(UUID userId, String templateCode, 
                                           Map<String, String> variables, UUID orderId) {
        log.debug("Sending notification to user: {} using template: {}", userId, templateCode);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        NotificationTemplate template = notificationTemplateRepository.findByCode(templateCode)
                .orElseThrow(() -> new ResourceNotFoundException("NotificationTemplate", "code", templateCode));

        if (!template.getActive()) {
            log.warn("Template {} is not active", templateCode);
            throw new IllegalStateException("Template is not active");
        }

        String content = processTemplateString(template.getTemplate(), variables);
        String subject = template.getSubject() != null ? processTemplateString(template.getSubject(), variables) : null;

        NotificationLog notification = NotificationLog.builder()
                .userId(userId)
                .orderId(orderId)
                .template(template)
                .type(template.getType())
                .status(NotificationStatus.PENDING)
                .recipient(getRecipient(user, template.getType()))
                .subject(subject)
                .content(content)
                .retryCount(0)
                .build();

        NotificationLog savedNotification = notificationLogRepository.save(notification);
        log.info("Created notification with id: {}", savedNotification.getId());

        // Simulate sending
        sendNotificationAsync(savedNotification);

        return savedNotification;
    }

    private void sendNotificationAsync(NotificationLog notification) {
        try {
            notificationServiceCircuitBreaker.executeSupplier(() -> {
                try {
                    // Simulate sending delay
                    Thread.sleep(50);

                    // Mock sending (95% success rate)
                    boolean success = Math.random() < 0.95;

                    if (success) {
                        notification.setStatus(NotificationStatus.SENT);
                        notification.setSentAt(LocalDateTime.now());
                        notification.setDeliveredAt(LocalDateTime.now());
                        log.info("Notification sent successfully: {}", notification.getId());
                        notificationsSentCounter.increment();
                    } else {
                        throw new RuntimeException("Failed to send notification");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Notification sending interrupted", e);
                }
                return null;
            });
        } catch (Exception e) {
            notification.setStatus(NotificationStatus.FAILED);
            notification.setErrorMessage(e.getMessage());
            log.warn("Notification failed: {}", notification.getId());
        } finally {
            notificationLogRepository.save(notification);
        }
    }

    @Transactional
    public NotificationLog sendNotification(NotificationEvent event) {
        log.debug("Sending notification to: {} using template: {}", event.getRecipient(), event.getTemplateCode());

        NotificationTemplate template = notificationTemplateRepository.findByCode(event.getTemplateCode())
                .orElseThrow(() -> new ResourceNotFoundException("NotificationTemplate", "code", event.getTemplateCode()));

        if (!template.getActive()) {
            throw new IllegalStateException("Template is not active");
        }

        String processedSubject = template.getSubject() != null ? 
            processTemplate(template.getSubject(), event.getTemplateVariables()) : null;
        String processedContent = processTemplate(template.getTemplate(), event.getTemplateVariables());

        NotificationLog notification = NotificationLog.builder()
                .userId(event.getUserId())
                .orderId(event.getOrderId())
                .template(template)
                .type(event.getType())
                .status(NotificationStatus.PENDING)
                .recipient(event.getRecipient())
                .subject(processedSubject)
                .content(processedContent)
                .retryCount(0)
                .build();

        NotificationLog savedNotification = notificationLogRepository.save(notification);
        sendNotificationAsync(savedNotification);
        return savedNotification;
    }

    @Transactional
    public void retryFailedNotifications() {
        log.debug("Retrying failed notifications");

        var failedNotifications = notificationLogRepository
                .findByStatusAndRetryCountLessThan(NotificationStatus.FAILED, MAX_RETRIES);

        for (NotificationLog notification : failedNotifications) {
            notification.setRetryCount(notification.getRetryCount() + 1);
            notification.setStatus(NotificationStatus.PENDING);
            notificationLogRepository.save(notification);

            sendNotificationAsync(notification);
            log.info("Retrying notification: {} (attempt {})", 
                    notification.getId(), notification.getRetryCount());
        }
    }

    private String processTemplate(String template, Map<String, Object> variables) {
        String result = template;
        Pattern pattern = Pattern.compile("\\{(\\w+)\\}");
        Matcher matcher = pattern.matcher(template);

        while (matcher.find()) {
            String variable = matcher.group(1);
            Object value = variables.get(variable);
            String stringValue = value != null ? value.toString() : "";
            result = result.replace("{" + variable + "}", stringValue);
        }

        return result;
    }

    private String processTemplateString(String template, Map<String, String> stringVariables) {
        String result = template;
        Pattern pattern = Pattern.compile("\\{(\\w+)\\}");
        Matcher matcher = pattern.matcher(template);

        while (matcher.find()) {
            String variable = matcher.group(1);
            String value = variables.getOrDefault(variable, "");
            result = result.replace("{" + variable + "}", value);
        }

        return result;
    }

    private String getRecipient(User user, NotificationType type) {
        return switch (type) {
            case EMAIL -> user.getEmail();
            case SMS -> user.getEmail(); // TODO: Add phone number field to User entity
            case PUSH_NOTIFICATION, IN_APP -> user.getId().toString();
        };
    }

    @Transactional
    public void sendOrderPlacedNotification(UUID userId, String orderNumber, String totalAmount, UUID orderId) {
        Map<String, String> variables = Map.of(
                "customerName", getUserName(userId),
                "orderNumber", orderNumber,
                "totalAmount", totalAmount
        );
        sendNotification(userId, "ORDER_PLACED", variables, orderId);
    }

    @Transactional
    public void sendOrderShippedNotification(UUID userId, String orderNumber, 
                                            String trackingNumber, String estimatedDelivery, UUID orderId) {
        Map<String, String> variables = Map.of(
                "customerName", getUserName(userId),
                "orderNumber", orderNumber,
                "trackingNumber", trackingNumber,
                "estimatedDelivery", estimatedDelivery
        );
        sendNotification(userId, "ORDER_SHIPPED", variables, orderId);
    }

    @Transactional
    public void sendPaymentFailedNotification(UUID userId, String orderNumber, UUID orderId) {
        Map<String, String> variables = Map.of(
                "customerName", getUserName(userId),
                "orderNumber", orderNumber
        );
        sendNotification(userId, "PAYMENT_FAILED", variables, orderId);
    }

    private String getUserName(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        return user.getFirstName() + " " + user.getLastName();
    }
}
