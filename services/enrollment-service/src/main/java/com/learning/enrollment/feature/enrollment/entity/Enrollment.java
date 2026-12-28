package com.learning.enrollment.feature.enrollment.entity;

import com.learning.enrollment.common.exception.BusinessException;
import com.learning.enrollment.common.persistence.BaseEntity;
import com.learning.enrollment.feature.enrollment.exception.EnrollmentErrorCode;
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

/** One student in one course. Enrolling again after a cancellation continues the same record. */
@Entity
@Table(name = "enrollments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Enrollment extends BaseEntity {

  @Column(nullable = false, updatable = false)
  private UUID studentId;

  @Column(nullable = false, length = 200)
  private String studentName;

  @Column(nullable = false, updatable = false)
  private UUID courseId;

  @Column(nullable = false, length = 200)
  private String courseTitle;

  @Column(nullable = false, updatable = false)
  private UUID instructorId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private EnrollmentStatus status;

  /** Grows with every status change, so that consumers can recognise an outdated event. */
  @Column(nullable = false)
  private int statusVersion;

  @Column(nullable = false)
  private Instant enrolledAt;

  private Instant cancelledAt;

  private Instant lessonsCompletedAt;

  private Instant assessmentPassedAt;

  private Instant completedAt;

  public static Enrollment create(
      UUID studentId, String studentName, CourseInfo course, Instant now) {
    Enrollment enrollment = new Enrollment();
    enrollment.studentId = studentId;
    enrollment.studentName = studentName;
    enrollment.courseId = course.id();
    enrollment.courseTitle = course.title();
    enrollment.instructorId = course.instructorId();
    enrollment.enrolledAt = now;
    enrollment.changeStatus(EnrollmentStatus.ACTIVE);
    return enrollment;
  }

  public void enrollAgain(String currentStudentName, String currentCourseTitle, Instant now) {
    if (status != EnrollmentStatus.CANCELLED) {
      throw new BusinessException(EnrollmentErrorCode.ENROLLMENT_EXISTS);
    }
    studentName = currentStudentName;
    courseTitle = currentCourseTitle;
    enrolledAt = now;
    cancelledAt = null;
    // The last missing result may have arrived while the enrollment was cancelled.
    if (hasEveryResult()) {
      complete(now);
    } else {
      changeStatus(EnrollmentStatus.ACTIVE);
    }
  }

  public void cancel(Instant now) {
    if (status != EnrollmentStatus.ACTIVE) {
      throw new BusinessException(EnrollmentErrorCode.ENROLLMENT_STATUS_CONFLICT);
    }
    cancelledAt = now;
    changeStatus(EnrollmentStatus.CANCELLED);
  }

  /** Returns true when this was the last thing missing and the course is now completed. */
  public boolean recordLessonsCompleted(Instant at, Instant now) {
    if (lessonsCompletedAt == null) {
      lessonsCompletedAt = at;
    }
    return completeIfReady(now);
  }

  /** Keeps the first passing attempt. Returns true when the course is now completed. */
  public boolean recordAssessmentPassed(Instant at, Instant now) {
    if (assessmentPassedAt == null) {
      assessmentPassedAt = at;
    }
    return completeIfReady(now);
  }

  private boolean completeIfReady(Instant now) {
    if (status != EnrollmentStatus.ACTIVE || !hasEveryResult()) {
      return false;
    }
    complete(now);
    return true;
  }

  private boolean hasEveryResult() {
    return lessonsCompletedAt != null && assessmentPassedAt != null;
  }

  private void complete(Instant now) {
    completedAt = now;
    changeStatus(EnrollmentStatus.COMPLETED);
  }

  private void changeStatus(EnrollmentStatus newStatus) {
    status = newStatus;
    statusVersion++;
  }

  /** What an enrollment keeps about its course. */
  public record CourseInfo(UUID id, String title, UUID instructorId) {}
}
