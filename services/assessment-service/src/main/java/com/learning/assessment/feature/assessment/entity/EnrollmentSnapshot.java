package com.learning.assessment.feature.assessment.entity;

import com.learning.assessment.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A copy of an enrollment owned by enrollment-service, kept up to date by its events. */
@Entity
@Table(name = "enrollment_snapshots")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EnrollmentSnapshot extends BaseEntity {

  @Column(nullable = false, updatable = false)
  private UUID enrollmentId;

  @Column(nullable = false, updatable = false)
  private UUID courseId;

  @Column(nullable = false, length = 200)
  private String courseTitle;

  @Column(nullable = false, updatable = false)
  private UUID studentId;

  @Column(nullable = false, length = 200)
  private String studentName;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private EnrollmentStatus status;

  @Column(nullable = false)
  private int statusVersion;

  public static EnrollmentSnapshot create(UUID enrollmentId, UUID courseId, UUID studentId) {
    EnrollmentSnapshot snapshot = new EnrollmentSnapshot();
    snapshot.enrollmentId = enrollmentId;
    snapshot.courseId = courseId;
    snapshot.studentId = studentId;
    return snapshot;
  }

  /** Ignores a change older than the one already stored. */
  public void change(
      EnrollmentStatus newStatus,
      int newStatusVersion,
      String newCourseTitle,
      String newStudentName) {
    if (newStatusVersion > statusVersion) {
      status = newStatus;
      statusVersion = newStatusVersion;
      courseTitle = newCourseTitle;
      studentName = newStudentName;
    }
  }

  /** A student who has completed the course may still take the assessment. */
  public boolean isEnrolled() {
    return status != EnrollmentStatus.CANCELLED;
  }
}
