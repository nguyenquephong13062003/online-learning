package com.learning.notification.feature.notification.entity;

import com.learning.notification.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** The text is not stored; it is built from these values in the reader's language. */
@Entity
@Table(name = "notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends BaseEntity {

  @Column(nullable = false, updatable = false)
  private UUID userId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, updatable = false, length = 20)
  private NotificationType type;

  @Column(nullable = false, updatable = false)
  private UUID courseId;

  @Column(nullable = false, updatable = false, length = 200)
  private String courseTitle;

  @Column(updatable = false, precision = 5, scale = 2)
  private BigDecimal score;

  @Column(updatable = false)
  private Boolean passed;

  private Instant readAt;

  public static Notification ofEnrollment(
      UUID userId, NotificationType type, UUID courseId, String courseTitle) {
    Notification notification = new Notification();
    notification.userId = userId;
    notification.type = type;
    notification.courseId = courseId;
    notification.courseTitle = courseTitle;
    return notification;
  }

  public static Notification ofGrade(
      UUID userId, UUID courseId, String courseTitle, BigDecimal score, boolean passed) {
    Notification notification =
        ofEnrollment(userId, NotificationType.ASSESSMENT_GRADED, courseId, courseTitle);
    notification.score = score;
    notification.passed = passed;
    return notification;
  }

  /** Keeps the first time, so the request may be repeated. */
  public void markRead(Instant now) {
    if (readAt == null) {
      readAt = now;
    }
  }
}
