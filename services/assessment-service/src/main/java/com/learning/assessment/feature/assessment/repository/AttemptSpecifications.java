package com.learning.assessment.feature.assessment.repository;

import com.learning.assessment.feature.assessment.entity.Attempt;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Data scopes and optional search filters. */
public final class AttemptSpecifications {

  private AttemptSpecifications() {}

  public static Specification<Attempt> hasId(UUID id) {
    return (root, query, builder) -> builder.equal(root.get("id"), id);
  }

  public static Specification<Attempt> ofAssessment(UUID assessmentId) {
    return (root, query, builder) -> builder.equal(root.get("assessment").get("id"), assessmentId);
  }

  public static Specification<Attempt> inCourse(UUID courseId) {
    return (root, query, builder) ->
        builder.equal(root.get("assessment").get("courseId"), courseId);
  }

  public static Specification<Attempt> ofInstructor(UUID instructorId) {
    return (root, query, builder) ->
        builder.equal(root.get("assessment").get("instructorId"), instructorId);
  }

  public static Specification<Attempt> ofStudent(UUID studentId) {
    return (root, query, builder) -> builder.equal(root.get("studentId"), studentId);
  }

  public static Specification<Attempt> isPassed(boolean passed) {
    return (root, query, builder) -> builder.equal(root.get("passed"), passed);
  }
}
