package com.learning.enrollment.feature.enrollment.repository;

import com.learning.enrollment.feature.enrollment.entity.Enrollment;
import com.learning.enrollment.feature.enrollment.entity.EnrollmentStatus;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Data scopes and optional search filters. */
public final class EnrollmentSpecifications {

  private EnrollmentSpecifications() {}

  public static Specification<Enrollment> hasId(UUID id) {
    return (root, query, builder) -> builder.equal(root.get("id"), id);
  }

  public static Specification<Enrollment> ofStudent(UUID studentId) {
    return (root, query, builder) -> builder.equal(root.get("studentId"), studentId);
  }

  public static Specification<Enrollment> ofInstructor(UUID instructorId) {
    return (root, query, builder) -> builder.equal(root.get("instructorId"), instructorId);
  }

  public static Specification<Enrollment> inCourse(UUID courseId) {
    return (root, query, builder) -> builder.equal(root.get("courseId"), courseId);
  }

  public static Specification<Enrollment> hasStatus(EnrollmentStatus status) {
    return (root, query, builder) -> builder.equal(root.get("status"), status);
  }
}
