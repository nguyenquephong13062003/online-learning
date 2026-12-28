package com.learning.progress.feature.progress.repository;

import com.learning.progress.feature.progress.entity.LessonCompletion;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LessonCompletionRepository extends JpaRepository<LessonCompletion, UUID> {

  boolean existsByCourseProgressIdAndLessonId(UUID courseProgressId, UUID lessonId);

  @Query(
      """
      select c.lessonId from LessonCompletion c
      where c.courseProgressId = :courseProgressId
      order by c.completedAt, c.id
      """)
  List<UUID> findLessonIds(UUID courseProgressId);

  @Query(
      """
      select new com.learning.progress.feature.progress.repository.LessonCount(
          c.courseProgressId, count(c))
      from LessonCompletion c
      where c.courseProgressId in :courseProgressIds
      group by c.courseProgressId
      """)
  List<LessonCount> countByCourseProgressIds(Collection<UUID> courseProgressIds);
}
