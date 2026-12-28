package com.learning.course.feature.course.repository;

import com.learning.course.feature.course.entity.Course;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/**
 * The locking queries make publishing and every change to the chapter or lesson list of one course
 * wait for each other, so a published course never has a list that differs from its event.
 */
public interface CourseRepository
    extends JpaRepository<Course, UUID>, JpaSpecificationExecutor<Course> {

  Optional<Course> findByIdAndInstructorId(UUID id, UUID instructorId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from Course c where c.id = :id and c.instructorId = :instructorId")
  Optional<Course> findForChange(UUID id, UUID instructorId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      select c from Course c
      where c.instructorId = :instructorId
        and c.id = (select ch.course.id from Chapter ch where ch.id = :chapterId)
      """)
  Optional<Course> findForChangeByChapterId(UUID chapterId, UUID instructorId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      select c from Course c
      where c.instructorId = :instructorId
        and c.id = (select l.chapter.course.id from Lesson l where l.id = :lessonId)
      """)
  Optional<Course> findForChangeByLessonId(UUID lessonId, UUID instructorId);
}
