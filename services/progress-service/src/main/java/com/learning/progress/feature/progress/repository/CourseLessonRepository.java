package com.learning.progress.feature.progress.repository;

import com.learning.progress.feature.progress.entity.CourseLesson;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CourseLessonRepository extends JpaRepository<CourseLesson, UUID> {

  boolean existsByCourseIdAndLessonId(UUID courseId, UUID lessonId);

  long countByCourseId(UUID courseId);

  @Query(
      """
      select new com.learning.progress.feature.progress.repository.LessonCount(
          l.courseId, count(l))
      from CourseLesson l
      where l.courseId in :courseIds
      group by l.courseId
      """)
  List<LessonCount> countByCourseIds(Collection<UUID> courseIds);
}
