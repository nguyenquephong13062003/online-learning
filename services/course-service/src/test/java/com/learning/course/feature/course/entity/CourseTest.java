package com.learning.course.feature.course.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.learning.course.common.exception.BusinessException;
import com.learning.course.feature.course.exception.CourseErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

class CourseTest {

  private static final Instant NOW = Instant.parse("2026-12-28T03:00:00Z");

  private final Course course = Course.create(UUID.randomUUID(), "Lan", "Java", null);

  @Test
  void publish_withLessons_recordsTheTime() {
    course.publish(1, NOW);

    assertThat(course.getStatus()).isEqualTo(CourseStatus.PUBLISHED);
    assertThat(course.getPublishedAt()).isEqualTo(NOW);
  }

  @Test
  void publish_withoutLessons_isRejected() {
    assertRejected(() -> course.publish(0, NOW), CourseErrorCode.COURSE_EMPTY);
  }

  @Test
  void publish_twice_isRejected() {
    course.publish(1, NOW);

    assertRejected(() -> course.publish(1, NOW), CourseErrorCode.COURSE_STATUS_CONFLICT);
  }

  @Test
  void archive_draft_isRejected() {
    assertRejected(() -> course.archive(NOW), CourseErrorCode.COURSE_STATUS_CONFLICT);
  }

  @Test
  void changeDetails_afterArchiving_isRejected() {
    course.publish(1, NOW);
    course.changeDetails("Java 25", "Mới");
    course.archive(NOW);

    assertThat(course.getTitle()).isEqualTo("Java 25");
    assertRejected(
        () -> course.changeDetails("Khác", null), CourseErrorCode.COURSE_STATUS_CONFLICT);
  }

  @Test
  void requireOpenStructure_afterPublishing_isRejected() {
    course.publish(1, NOW);

    assertRejected(course::requireOpenStructure, CourseErrorCode.COURSE_STRUCTURE_LOCKED);
  }

  private static void assertRejected(ThrowingCallable action, CourseErrorCode expected) {
    assertThatThrownBy(action)
        .isInstanceOfSatisfying(
            BusinessException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(expected));
  }
}
