package com.learning.user.feature.user.client;

import com.learning.user.common.config.RemoteCaller;
import com.learning.user.common.exception.BusinessException;
import com.learning.user.common.exception.CommonErrorCode;
import com.learning.user.feature.user.client.KeycloakAdminApi.AccountState;
import com.learning.user.feature.user.client.KeycloakAdminApi.NewAccount;
import com.learning.user.feature.user.client.KeycloakAdminApi.Password;
import com.learning.user.feature.user.exception.UserErrorCode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

/** Creates and changes login accounts in Keycloak. */
@Slf4j
@Component
@RequiredArgsConstructor
public class KeycloakAccountClient {

  private static final String KEYCLOAK = "keycloak";
  private static final String INSTRUCTORS = "instructors";

  /** Keycloak puts every new account here, so that people who register are students. */
  private static final String DEFAULT_GROUP = "students";

  private final KeycloakAdminApi keycloakAdminApi;
  private final RemoteCaller remoteCaller;

  /** Returns the ID of the new account. */
  public UUID createInstructor(String email, String fullName, String temporaryPassword) {
    UUID id = create(email, fullName, temporaryPassword);
    try {
      String groupId =
          remoteCaller.call(KEYCLOAK, () -> keycloakAdminApi.getGroup(DEFAULT_GROUP)).id();
      remoteCaller.call(KEYCLOAK, () -> keycloakAdminApi.leaveGroup(id, groupId));
      return id;
    } catch (RuntimeException ex) {
      deleteQuietly(id);
      throw ex;
    }
  }

  public void enable(UUID id) {
    changeState(id, true);
  }

  /** Also ends every session, so that no new access token can be obtained. */
  public void disable(UUID id) {
    changeState(id, false);
    remoteCaller.call(KEYCLOAK, () -> keycloakAdminApi.endSessions(id));
  }

  /** Undoes a creation. The caller is already handling a failure, so another one is only logged. */
  public void deleteQuietly(UUID id) {
    try {
      remoteCaller.call(KEYCLOAK, () -> keycloakAdminApi.deleteUser(id));
    } catch (RuntimeException ex) {
      log.error("Account {} has no profile and must be deleted in Keycloak by hand", id, ex);
    }
  }

  private UUID create(String email, String fullName, String temporaryPassword) {
    // Vietnamese names end with the given name, and Keycloak shows "firstName lastName".
    String name = fullName.strip();
    int lastSpace = name.lastIndexOf(' ');
    var account =
        new NewAccount(
            email,
            email,
            lastSpace < 0 ? name : name.substring(0, lastSpace).strip(),
            lastSpace < 0 ? null : name.substring(lastSpace + 1),
            true,
            true,
            List.of("/" + INSTRUCTORS),
            List.of(new Password("password", temporaryPassword, true)));
    try {
      var response = remoteCaller.callOnce(KEYCLOAK, () -> keycloakAdminApi.createUser(account));
      String location = Objects.requireNonNull(response.getHeaders().getLocation()).getPath();
      return UUID.fromString(location.substring(location.lastIndexOf('/') + 1));
    } catch (HttpClientErrorException.Conflict ex) {
      throw new BusinessException(UserErrorCode.USER_EMAIL_EXISTS);
    } catch (HttpClientErrorException.BadRequest ex) {
      // For example a password or a name that the realm's policy refuses.
      throw new BusinessException(CommonErrorCode.VALIDATION_FAILED);
    }
  }

  private void changeState(UUID id, boolean enabled) {
    try {
      remoteCaller.call(KEYCLOAK, () -> keycloakAdminApi.updateUser(id, new AccountState(enabled)));
    } catch (HttpClientErrorException.NotFound ex) {
      throw new BusinessException(UserErrorCode.USER_NOT_FOUND);
    }
  }
}
