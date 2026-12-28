package com.learning.user.feature.user.client;

import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.PostExchange;
import org.springframework.web.service.annotation.PutExchange;

/** The part of the Keycloak Admin REST API used here. */
public interface KeycloakAdminApi {

  @PostExchange("/users")
  ResponseEntity<Void> createUser(@RequestBody NewAccount account);

  @PutExchange("/users/{id}")
  ResponseEntity<Void> updateUser(@PathVariable UUID id, @RequestBody AccountState state);

  @DeleteExchange("/users/{id}")
  ResponseEntity<Void> deleteUser(@PathVariable UUID id);

  @PostExchange("/users/{id}/logout")
  ResponseEntity<Void> endSessions(@PathVariable UUID id);

  @GetExchange("/group-by-path/{name}")
  Group getGroup(@PathVariable String name);

  @DeleteExchange("/users/{id}/groups/{groupId}")
  ResponseEntity<Void> leaveGroup(@PathVariable UUID id, @PathVariable String groupId);

  record NewAccount(
      String username,
      String email,
      String firstName,
      String lastName,
      boolean enabled,
      boolean emailVerified,
      List<String> groups,
      List<Password> credentials) {}

  record Password(String type, String value, boolean temporary) {

    @Override
    public String toString() {
      return "Password[hidden]";
    }
  }

  record AccountState(boolean enabled) {}

  record Group(String id, String name) {}
}
