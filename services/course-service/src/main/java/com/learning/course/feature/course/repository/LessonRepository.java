package com.learning.course.feature.course.repository;

import com.learning.course.feature.course.entity.Lesson;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LessonRepository extends JpaRepository<Lesson, UUID> {

  boolean existsByChapterId(UUID chapterId);

  @Query("select l.id from Lesson l where l.chapter.course.id = :courseId")
  List<UUID> findIdsByCourseId(UUID courseId);

  @Query(
      """
      select new com.learning.course.feature.course.repository.LessonOutline(
          l.id, l.chapter.id, l.title, l.sortOrder)
      from Lesson l
      where l.chapter.course.id = :courseId
      order by l.sortOrder, l.createdAt
      """)
  List<LessonOutline> findOutline(UUID courseId);

  @Query(
      """
      select new com.learning.course.feature.course.repository.LessonOutline(
          l.id, l.chapter.id, l.title, l.sortOrder)
      from Lesson l
      where l.chapter.id = :chapterId
      order by l.sortOrder, l.createdAt
      """)
  List<LessonOutline> findChapterOutline(UUID chapterId);

  @Query(
      """
      select new com.learning.course.feature.course.repository.LessonCount(
          l.chapter.course.id, count(l))
      from Lesson l
      where l.chapter.course.id in :courseIds
      group by l.chapter.course.id
      """)
  List<LessonCount> countByCourseIds(Collection<UUID> courseIds);

  @Query("select l from Lesson l join fetch l.chapter ch join fetch ch.course where l.id = :id")
  Optional<Lesson> findWithCourse(UUID id);

  @Query(
      """
      select l from Lesson l join fetch l.chapter ch join fetch ch.course c
      where l.id = :id and c.instructorId = :instructorId
      """)
  Optional<Lesson> findOwned(UUID id, UUID instructorId);

  @Query(
      """
      select l from Lesson l join fetch l.chapter ch join fetch ch.course c
      where l.id = :id
        and exists (
          select 1 from EnrollmentSnapshot e
          where e.courseId = c.id and e.studentId = :studentId and e.status <> CANCELLED)
      """)
  Optional<Lesson> findForStudent(UUID id, UUID studentId);
}
