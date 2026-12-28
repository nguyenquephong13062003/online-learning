package com.learning.assessment.common.security;

/** Realm roles defined in Keycloak. SERVICE is held only by the services themselves. */
public enum Role {
  ADMIN,
  INSTRUCTOR,
  STUDENT,
  SERVICE
}
