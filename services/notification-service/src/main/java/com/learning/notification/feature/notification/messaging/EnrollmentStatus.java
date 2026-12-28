package com.learning.notification.feature.notification.messaging;

import com.learning.notification.feature.notification.entity.NotificationType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The states published by enrollment-service, and what the student is told about each. */
@Getter
@RequiredArgsConstructor
public enum EnrollmentStatus {
  ACTIVE(NotificationType.ENROLLED),
  CANCELLED(NotificationType.CANCELLED),
  COMPLETED(NotificationType.COMPLETED);

  private final NotificationType notificationType;
}
