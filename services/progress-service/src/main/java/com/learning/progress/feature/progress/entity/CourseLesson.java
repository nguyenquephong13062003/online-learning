package com.learning.progress.feature.progress.entity;

import com.learning.progress.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A lesson that counts towards a course, copied when course-service published the course. */
@Entity
@Table(name = "course_lessons")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CourseLesson extends BaseEntity {

  @Column(nullable = false, updatable = false)
  private UUID courseId;

  @Column(nullable = false, updatable = false)
  private UUID lessonId;

  public static CourseLesson create(UUID courseId, UUID lessonId) {
    CourseLesson lesson = new CourseLesson();
    lesson.courseId = courseId;
    lesson.lessonId = lessonId;
    return lesson;
  }
}
