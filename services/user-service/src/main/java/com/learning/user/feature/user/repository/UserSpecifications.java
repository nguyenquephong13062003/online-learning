package com.learning.user.feature.user.repository;

import com.learning.user.common.persistence.LikePattern;
import com.learning.user.feature.user.entity.User;
import com.learning.user.feature.user.entity.UserRole;
import com.learning.user.feature.user.entity.UserStatus;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import org.springframework.data.jpa.domain.Specification;

/** Optional search filters; each one is added only when the caller uses it. */
public final class UserSpecifications {

  private UserSpecifications() {}

  /** Matches the full name or the email without case or accents. */
  public static Specification<User> matches(String text) {
    return (root, query, builder) -> {
      Expression<String> pattern = normalized(builder, builder.literal(LikePattern.contains(text)));
      return builder.or(
          builder.like(normalized(builder, root.get("fullName")), pattern, LikePattern.ESCAPE),
          builder.like(normalized(builder, root.get("email")), pattern, LikePattern.ESCAPE));
    };
  }

  public static Specification<User> hasRole(UserRole role) {
    return (root, query, builder) -> builder.equal(root.get("role"), role);
  }

  public static Specification<User> hasStatus(UserStatus status) {
    return (root, query, builder) -> builder.equal(root.get("status"), status);
  }

  private static Expression<String> normalized(CriteriaBuilder builder, Expression<String> text) {
    return builder.function("unaccent", String.class, builder.lower(text));
  }
}
