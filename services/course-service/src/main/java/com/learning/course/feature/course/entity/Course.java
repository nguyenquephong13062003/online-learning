package com.learning.course.feature.course.entity;

import com.learning.course.common.exception.BusinessException;
import com.learning.course.common.persistence.BaseEntity;
import com.learning.course.feature.course.exception.CourseErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "courses")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Course extends BaseEntity {

  @Column(nullable = false, updatable = false)
  private UUID instructorId;

  @Column(nullable = false, updatable = false, length = 200)
  private String instructorName;

  @Column(nullable = false, length = 200)
  private String title;

  @Column(length = 5000)
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private CourseStatus status;

  private Instant publishedAt;

  private Instant archivedAt;

  public static Course create(
      UUID instructorId, String instructorName, String title, String description) {
    Course course = new Course();
    course.instructorId = instructorId;
    course.instructorName = instructorName;
    course.title = title;
    course.description = description;
    course.status = CourseStatus.DRAFT;
    return course;
  }

  public void changeDetails(String newTitle, String newDescription) {
    requireEditable();
    title = newTitle;
    description = newDescription;
  }

  public void publish(int lessonCount, Instant now) {
    if (status != CourseStatus.DRAFT) {
      throw new BusinessException(CourseErrorCode.COURSE_STATUS_CONFLICT);
    }
    if (lessonCount == 0) {
      throw new BusinessException(CourseErrorCode.COURSE_EMPTY);
    }
    status = CourseStatus.PUBLISHED;
    publishedAt = now;
  }

  public void archive(Instant now) {
    if (status != CourseStatus.PUBLISHED) {
      throw new BusinessException(CourseErrorCode.COURSE_STATUS_CONFLICT);
    }
    status = CourseStatus.ARCHIVED;
    archivedAt = now;
  }

  /** Titles and content may still be corrected after publishing, but not in an archived course. */
  public void requireEditable() {
    if (status == CourseStatus.ARCHIVED) {
      throw new BusinessException(CourseErrorCode.COURSE_STATUS_CONFLICT);
    }
  }

  /** The lesson list is fixed once published, because every student's progress is counted on it. */
  public void requireOpenStructure() {
    if (status != CourseStatus.DRAFT) {
      throw new BusinessException(CourseErrorCode.COURSE_STRUCTURE_LOCKED);
    }
  }
}
