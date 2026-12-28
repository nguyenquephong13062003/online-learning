package com.learning.assessment.feature.assessment.repository;

import com.learning.assessment.feature.assessment.entity.Question;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface QuestionRepository extends JpaRepository<Question, UUID> {

  long countByAssessmentId(UUID assessmentId);

  @Query(
      """
      select q from Question q left join fetch q.options
      where q.assessment.id = :assessmentId
      order by q.sortOrder, q.createdAt, q.id
      """)
  List<Question> findWithOptions(UUID assessmentId);

  @Query(
      """
      select new com.learning.assessment.feature.assessment.repository.QuestionCount(
          q.assessment.id, count(q))
      from Question q
      where q.assessment.id in :assessmentIds
      group by q.assessment.id
      """)
  List<QuestionCount> countByAssessmentIds(Collection<UUID> assessmentIds);
}
