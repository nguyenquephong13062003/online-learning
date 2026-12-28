package com.learning.course.feature.course.repository;

import com.learning.course.common.persistence.LikePattern;
import com.learning.course.feature.course.entity.Course;
import com.learning.course.feature.course.entity.CourseStatus;
import com.learning.course.feature.course.entity.EnrollmentSnapshot;
import com.learning.course.feature.course.entity.EnrollmentStatus;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Who sees which course, and the optional search filters. */
public final class CourseSpecifications {

  private CourseSpecifications() {}

  public static Specification<Course> hasId(UUID id) {
    return (root, query, builder) -> builder.equal(root.get("id"), id);
  }

  public static Specification<Course> hasStatus(CourseStatus status) {
    return (root, query, builder) -> builder.equal(root.get("status"), status);
  }

  public static Specification<Course> taughtBy(UUID instructorId) {
    return (root, query, builder) -> builder.equal(root.get("instructorId"), instructorId);
  }

  /** An archived course stays visible to the students who are still in it. */
  public static Specification<Course> archivedButStudiedBy(UUID studentId) {
    return (root, query, builder) -> {
      var subquery = query.subquery(UUID.class);
      var enrollment = subquery.from(EnrollmentSnapshot.class);
      subquery
          .select(enrollment.get("courseId"))
          .where(
              builder.equal(enrollment.get("courseId"), root.get("id")),
              builder.equal(enrollment.get("studentId"), studentId),
              builder.notEqual(enrollment.get("status"), EnrollmentStatus.CANCELLED));
      return builder.and(
          builder.equal(root.get("status"), CourseStatus.ARCHIVED), builder.exists(subquery));
    };
  }

  /** Matches without case or accents. */
  public static Specification<Course> titleContains(String text) {
    return (root, query, builder) ->
        builder.like(
            normalized(builder, root.get("title")),
            normalized(builder, builder.literal(LikePattern.contains(text))),
            LikePattern.ESCAPE);
  }

  private static Expression<String> normalized(CriteriaBuilder builder, Expression<String> text) {
    return builder.function("unaccent", String.class, builder.lower(text));
  }
}
