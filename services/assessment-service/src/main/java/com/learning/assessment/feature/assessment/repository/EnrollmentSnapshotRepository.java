package com.learning.assessment.feature.assessment.repository;

import com.learning.assessment.feature.assessment.entity.EnrollmentSnapshot;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface EnrollmentSnapshotRepository extends JpaRepository<EnrollmentSnapshot, UUID> {

  Optional<EnrollmentSnapshot> findByEnrollmentId(UUID enrollmentId);

  /** Locks the row, so that submissions of one student in one course are counted one by one. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      "select e from EnrollmentSnapshot e where e.courseId = :courseId and e.studentId = :studentId")
  Optional<EnrollmentSnapshot> findForSubmission(UUID courseId, UUID studentId);
}
