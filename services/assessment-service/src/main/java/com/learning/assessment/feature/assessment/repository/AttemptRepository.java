package com.learning.assessment.feature.assessment.repository;

import com.learning.assessment.feature.assessment.entity.Attempt;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface AttemptRepository
    extends JpaRepository<Attempt, UUID>, JpaSpecificationExecutor<Attempt> {

  /** Loads the assessments together with the page, because every row shows its course. */
  @Override
  @EntityGraph(attributePaths = "assessment")
  Page<Attempt> findAll(Specification<Attempt> filter, Pageable pageable);

  Optional<Attempt> findByStudentIdAndIdempotencyKey(UUID studentId, String idempotencyKey);

  long countByAssessmentIdAndStudentId(UUID assessmentId, UUID studentId);

  @Query(
      """
      select new com.learning.assessment.feature.assessment.repository.AttemptTotals(
          count(a), max(a.score), count(case when a.passed = true then 1 end))
      from Attempt a
      where a.assessment.id = :assessmentId and a.studentId = :studentId
      """)
  AttemptTotals sumUp(UUID assessmentId, UUID studentId);
}
