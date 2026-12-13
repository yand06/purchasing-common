package com.laawe.purchasing.common.dto;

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
public class NotificationRequest {
    private UUID notificationIdf;
    private String notificationType;
    private String serviceName;
    private String recipientUsername;
    private String recipientEmail;
    private String subject;
    private String message;
    private Map<String, Object> payload;
    private LocalDateTime createdAt;
}
