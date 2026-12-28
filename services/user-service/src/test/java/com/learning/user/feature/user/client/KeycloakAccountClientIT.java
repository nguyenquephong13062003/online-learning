package com.learning.user.feature.user.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.learning.user.common.config.RemoteServiceFactory;
import com.learning.user.common.exception.BusinessException;
import com.learning.user.feature.user.exception.UserErrorCode;
import com.learning.user.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

@IntegrationTest
class KeycloakAccountClientIT {

  interface AccountReader {

    @GetExchange("/users/{id}")
    Map<String, Object> getUser(@PathVariable UUID id);

    @GetExchange("/users/{id}/role-mappings/realm/composite")
    List<Map<String, Object>> getRoles(@PathVariable UUID id);
  }

  private final KeycloakAccountClient accountClient;
  private final AccountReader reader;

  KeycloakAccountClientIT(
      @Autowired KeycloakAccountClient accountClient,
      @Autowired RemoteServiceFactory factory,
      @Value("${learning.services.keycloak-admin-url}") String adminUrl) {
    this.accountClient = accountClient;
    this.reader = factory.create(AccountReader.class, adminUrl);
  }

  @Test
  void createInstructor_newAccount_hasOnlyTheInstructorRole() {
    UUID id = create("Trần Thị Lan");

    assertThat(reader.getRoles(id))
        .extracting(role -> role.get("name"))
        .contains("INSTRUCTOR")
        .doesNotContain("STUDENT", "ADMIN", "SERVICE");
    assertThat(reader.getUser(id))
        .containsEntry("firstName", "Trần Thị")
        .containsEntry("lastName", "Lan")
        .containsEntry("requiredActions", List.of("UPDATE_PASSWORD"));
  }

  @Test
  void disable_deletedAccount_isReportedAsUnknownUser() {
    UUID id = create("Lan");
    accountClient.deleteQuietly(id);
    // A second attempt finds nothing to delete, which must not hide the original failure.
    accountClient.deleteQuietly(id);

    assertThatThrownBy(() -> accountClient.disable(id))
        .isInstanceOfSatisfying(
            BusinessException.class,
            ex -> assertThat(ex.getErrorCode()).isEqualTo(UserErrorCode.USER_NOT_FOUND));
  }

  private UUID create(String fullName) {
    return accountClient.createInstructor(
        UUID.randomUUID() + "@example.com", fullName, "Doi-ngay-lan-dau-1");
  }
}
