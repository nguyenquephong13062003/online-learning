package com.learning.user.feature.user.entity;

import com.learning.user.common.exception.BusinessException;
import com.learning.user.common.persistence.BaseEntity;
import com.learning.user.feature.user.exception.UserErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** The profile of a Keycloak account. Keycloak owns the login, the name and the email. */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

  @Column(nullable = false, updatable = false)
  private UUID keycloakUserId;

  @Column(nullable = false, length = 254)
  private String email;

  @Column(nullable = false, length = 200)
  private String fullName;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private UserRole role;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private UserStatus status;

  public static User create(UUID keycloakUserId, String email, String fullName, UserRole role) {
    User user = new User();
    user.keycloakUserId = keycloakUserId;
    user.copyFromAccount(email, fullName, role);
    user.status = UserStatus.ACTIVE;
    return user;
  }

  public final void copyFromAccount(String newEmail, String newFullName, UserRole newRole) {
    email = newEmail;
    fullName = newFullName;
    role = newRole;
  }

  public void requireStatus(UserStatus expected) {
    if (status != expected) {
      throw new BusinessException(UserErrorCode.USER_STATUS_CONFLICT);
    }
  }

  public void disable() {
    requireStatus(UserStatus.ACTIVE);
    status = UserStatus.DISABLED;
  }

  public void enable() {
    requireStatus(UserStatus.DISABLED);
    status = UserStatus.ACTIVE;
  }
}
