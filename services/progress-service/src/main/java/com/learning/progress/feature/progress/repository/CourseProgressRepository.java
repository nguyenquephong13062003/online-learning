package com.learning.progress.feature.progress.repository;

import com.learning.progress.feature.progress.entity.CourseProgress;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CourseProgressRepository
    extends JpaRepository<CourseProgress, UUID>, JpaSpecificationExecutor<CourseProgress> {

  /** Locks the row, so that the last two lessons finished together still send one event. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      select p from CourseProgress p
      where p.enrollmentId = :enrollmentId and p.studentId = :studentId
      """)
  Optional<CourseProgress> findForChangeByStudent(UUID enrollmentId, UUID studentId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from CourseProgress p where p.enrollmentId = :enrollmentId")
  Optional<CourseProgress> findForChange(UUID enrollmentId);
}
