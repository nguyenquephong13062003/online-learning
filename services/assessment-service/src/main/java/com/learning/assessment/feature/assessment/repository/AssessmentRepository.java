package com.learning.assessment.feature.assessment.repository;

import com.learning.assessment.feature.assessment.entity.Assessment;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/**
 * The locking queries make publishing and every change to the questions of one assessment wait for
 * each other, so a published assessment can never change.
 */
public interface AssessmentRepository
    extends JpaRepository<Assessment, UUID>, JpaSpecificationExecutor<Assessment> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from Assessment a where a.id = :id and a.instructorId = :instructorId")
  Optional<Assessment> findForChange(UUID id, UUID instructorId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      select a from Assessment a
      where a.instructorId = :instructorId
        and a.id = (select q.assessment.id from Question q where q.id = :questionId)
      """)
  Optional<Assessment> findForChangeByQuestionId(UUID questionId, UUID instructorId);

  @Query(
      """
      select a from Assessment a
      where a.id = :id
        and a.status = com.learning.assessment.feature.assessment.entity.AssessmentStatus.PUBLISHED
      """)
  Optional<Assessment> findPublished(UUID id);
}
