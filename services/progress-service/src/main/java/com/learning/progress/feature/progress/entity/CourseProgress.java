package com.learning.progress.feature.progress.entity;

import com.learning.progress.common.exception.BusinessException;
import com.learning.progress.common.persistence.BaseEntity;
import com.learning.progress.feature.progress.exception.ProgressErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** The progress of one enrollment. It is kept when the student cancels and comes back later. */
@Entity
@Table(name = "course_progress")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CourseProgress extends BaseEntity {

  @Column(nullable = false, updatable = false)
  private UUID enrollmentId;

  @Column(nullable = false, updatable = false)
  private UUID courseId;

  @Column(nullable = false, updatable = false)
  private UUID studentId;

  @Column(nullable = false, updatable = false)
  private UUID instructorId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private EnrollmentStatus enrollmentStatus;

  @Column(nullable = false)
  private int statusVersion;

  private Instant completedAt;

  public static CourseProgress create(
      UUID enrollmentId, UUID courseId, UUID studentId, UUID instructorId) {
    CourseProgress progress = new CourseProgress();
    progress.enrollmentId = enrollmentId;
    progress.courseId = courseId;
    progress.studentId = studentId;
    progress.instructorId = instructorId;
    return progress;
  }

  /** Ignores a change older than the one already stored. */
  public void changeEnrollmentStatus(EnrollmentStatus newStatus, int newStatusVersion) {
    if (newStatusVersion > statusVersion) {
      enrollmentStatus = newStatus;
      statusVersion = newStatusVersion;
    }
  }

  public void requireEnrolled() {
    if (enrollmentStatus == EnrollmentStatus.CANCELLED) {
      throw new BusinessException(ProgressErrorCode.ENROLLMENT_NOT_ACTIVE);
    }
  }

  /** Returns true only the first time every lesson is done. */
  public boolean completeIfDone(long completedLessons, long totalLessons, Instant now) {
    if (completedAt != null || completedLessons < totalLessons) {
      return false;
    }
    completedAt = now;
    return true;
  }
}
