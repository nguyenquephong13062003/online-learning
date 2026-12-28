package com.learning.assessment.feature.assessment.repository;

import com.learning.assessment.feature.assessment.entity.Assessment;
import com.learning.assessment.feature.assessment.entity.AssessmentStatus;
import com.learning.assessment.feature.assessment.entity.EnrollmentSnapshot;
import com.learning.assessment.feature.assessment.entity.EnrollmentStatus;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Data scopes and optional search filters. */
public final class AssessmentSpecifications {

  private AssessmentSpecifications() {}

  public static Specification<Assessment> hasId(UUID id) {
    return (root, query, builder) -> builder.equal(root.get("id"), id);
  }

  public static Specification<Assessment> inCourse(UUID courseId) {
    return (root, query, builder) -> builder.equal(root.get("courseId"), courseId);
  }

  public static Specification<Assessment> hasStatus(AssessmentStatus status) {
    return (root, query, builder) -> builder.equal(root.get("status"), status);
  }

  public static Specification<Assessment> ofInstructor(UUID instructorId) {
    return (root, query, builder) -> builder.equal(root.get("instructorId"), instructorId);
  }

  /** Published, in a course the student is taking or has completed. */
  public static Specification<Assessment> openToStudent(UUID studentId) {
    return (root, query, builder) -> {
      var subquery = query.subquery(UUID.class);
      var enrollment = subquery.from(EnrollmentSnapshot.class);
      subquery
          .select(enrollment.get("courseId"))
          .where(
              builder.equal(enrollment.get("courseId"), root.get("courseId")),
              builder.equal(enrollment.get("studentId"), studentId),
              builder.notEqual(enrollment.get("status"), EnrollmentStatus.CANCELLED));
      return builder.and(
          builder.equal(root.get("status"), AssessmentStatus.PUBLISHED), builder.exists(subquery));
    };
  }
}
