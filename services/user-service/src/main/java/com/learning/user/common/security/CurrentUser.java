package com.learning.user.common.security;

import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/** The caller of the current request, taken from the verified token. */
@Component
public class CurrentUser {

  private static final int MAX_NAME_LENGTH = 200;

  /** The Keycloak user ID (the token subject). */
  public UUID id() {
    return UUID.fromString(authentication().getName());
  }

  /** The full name, or the login name of an account that has none. */
  public String displayName() {
    String name = claim("name");
    if (name == null || name.isBlank()) {
      name = claim("preferred_username");
    }
    return name.length() > MAX_NAME_LENGTH ? name.substring(0, MAX_NAME_LENGTH) : name;
  }

  public String email() {
    return claim("email");
  }

  public boolean hasRole(Role role) {
    return authentication().getAuthorities().stream()
        .anyMatch(authority -> ("ROLE_" + role.name()).equals(authority.getAuthority()));
  }

  private static String claim(String name) {
    return ((JwtAuthenticationToken) authentication()).getToken().getClaimAsString(name);
  }

  private static Authentication authentication() {
    return SecurityContextHolder.getContext().getAuthentication();
  }
}
