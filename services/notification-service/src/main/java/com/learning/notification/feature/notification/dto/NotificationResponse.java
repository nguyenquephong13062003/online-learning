package com.learning.notification.feature.notification.dto;

import com.learning.notification.feature.notification.entity.NotificationType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
    UUID id,
    NotificationType type,
    String message,
    UUID courseId,
    String courseTitle,
    BigDecimal score,
    Boolean passed,
    Instant readAt,
    Instant createdAt) {}
