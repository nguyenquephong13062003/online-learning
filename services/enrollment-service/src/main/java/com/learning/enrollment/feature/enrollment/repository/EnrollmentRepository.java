package com.learning.enrollment.feature.enrollment.repository;

import com.learning.enrollment.feature.enrollment.entity.Enrollment;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Requests and events may change one enrollment at the same moment, so changes lock the row. */
public interface EnrollmentRepository
    extends JpaRepository<Enrollment, UUID>, JpaSpecificationExecutor<Enrollment> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from Enrollment e where e.id = :id")
  Optional<Enrollment> findForChange(UUID id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from Enrollment e where e.id = :id and e.studentId = :studentId")
  Optional<Enrollment> findForChangeByStudent(UUID id, UUID studentId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from Enrollment e where e.courseId = :courseId and e.studentId = :studentId")
  Optional<Enrollment> findForChangeByCourse(UUID courseId, UUID studentId);
}
