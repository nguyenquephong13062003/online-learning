package com.learning.progress.feature.progress.repository;

import com.learning.progress.feature.progress.entity.CourseProgress;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Data scopes and optional search filters. */
public final class CourseProgressSpecifications {

  private CourseProgressSpecifications() {}

  public static Specification<CourseProgress> ofEnrollment(UUID enrollmentId) {
    return (root, query, builder) -> builder.equal(root.get("enrollmentId"), enrollmentId);
  }

  public static Specification<CourseProgress> ofStudent(UUID studentId) {
    return (root, query, builder) -> builder.equal(root.get("studentId"), studentId);
  }

  public static Specification<CourseProgress> ofInstructor(UUID instructorId) {
    return (root, query, builder) -> builder.equal(root.get("instructorId"), instructorId);
  }

  public static Specification<CourseProgress> inCourse(UUID courseId) {
    return (root, query, builder) -> builder.equal(root.get("courseId"), courseId);
  }
}
