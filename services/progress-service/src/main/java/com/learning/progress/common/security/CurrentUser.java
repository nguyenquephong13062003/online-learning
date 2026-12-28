package com.learning.progress.common.security;

import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** The caller of the current request, taken from the verified token. */
@Component
public class CurrentUser {

  /** The Keycloak user ID (the token subject). */
  public UUID id() {
    return UUID.fromString(authentication().getName());
  }

  public boolean hasRole(Role role) {
    return authentication().getAuthorities().stream()
        .anyMatch(authority -> ("ROLE_" + role.name()).equals(authority.getAuthority()));
  }

  private static Authentication authentication() {
    return SecurityContextHolder.getContext().getAuthentication();
  }
}
