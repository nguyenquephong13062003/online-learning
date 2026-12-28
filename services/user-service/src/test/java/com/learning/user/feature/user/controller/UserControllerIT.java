package com.learning.user.feature.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.user.common.security.Role;
import com.learning.user.support.ApiClient;
import com.learning.user.support.ApiClient.User;
import com.learning.user.support.IntegrationTest;
import com.learning.user.support.KeycloakLogin;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class UserControllerIT {

  private static final String USERS = "/api/v1/users";
  private static final String PASSWORD = "Doi-ngay-lan-dau-1";

  private final User admin = User.random(Role.ADMIN);

  private final ApiClient api;
  private final KeycloakLogin login;

  UserControllerIT(@Autowired ApiClient api, @Autowired KeycloakLogin login) {
    this.api = api;
    this.login = login;
  }

  @Test
  void getMine_realStudentToken_createsTheProfile() throws Exception {
    String token = login.asDemoUser("student1@learning.example").accessToken();

    api.getWithToken(token, USERS + "/me")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.userId").value("00000000-0000-4000-8000-000000000004"))
        .andExpect(jsonPath("$.data.fullName").value("Nguyễn Văn An"))
        .andExpect(jsonPath("$.data.email").value("student1@learning.example"))
        .andExpect(jsonPath("$.data.role").value("STUDENT"))
        .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    api.getWithToken(token, USERS).andExpect(status().isForbidden());
  }

  @Test
  void getMine_nameChangedInKeycloak_updatesTheSameProfile() throws Exception {
    User before = User.random(Role.STUDENT);
    api.get(before, USERS + "/me").andExpect(status().isOk());
    User after = new User(Role.STUDENT, before.id(), "Tên Mới", "moi-" + before.email());

    api.get(after, USERS + "/me").andExpect(jsonPath("$.data.fullName").value("Tên Mới"));

    api.get(admin, USERS + "/{id}", before.id())
        .andExpect(jsonPath("$.data.fullName").value("Tên Mới"))
        .andExpect(jsonPath("$.data.email").value(after.email()));
  }

  @Test
  void getMine_manyFirstRequestsAtOnce_allSucceed() throws Exception {
    User student = User.random(Role.STUDENT);

    try (var executor = Executors.newFixedThreadPool(4)) {
      var calls =
          IntStream.range(0, 4)
              .mapToObj(i -> CompletableFuture.supplyAsync(() -> statusOfMine(student), executor))
              .toList();

      assertThat(calls).extracting(CompletableFuture::join).containsOnly(200);
    }
  }

  @Test
  void create_instructor_canLogInOnlyAfterChangingThePassword() throws Exception {
    String email = UUID.randomUUID() + "@example.com";

    var created = create(email.toUpperCase());
    created
        .andExpect(status().isCreated())
        .andExpect(header().exists("Location"))
        .andExpect(jsonPath("$.data.email").value(email))
        .andExpect(jsonPath("$.data.role").value("INSTRUCTOR"))
        .andExpect(jsonPath("$.data.temporaryPassword").doesNotExist());

    // Keycloak answers this for a correct password when an action, here a new password, is due.
    assertThat(login.as(email, PASSWORD).error()).isEqualTo("Account is not fully set up");
    assertThat(login.as(email, "wrong-password").error()).isEqualTo("Invalid user credentials");
  }

  @Test
  void create_emailAlreadyInUse_returnsConflict() throws Exception {
    String email = UUID.randomUUID() + "@example.com";
    create(email).andExpect(status().isCreated());

    create(email)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("USER_EMAIL_EXISTS"));
    // This account exists only in Keycloak, because its owner has never opened the profile.
    create("student2@learning.example")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("USER_EMAIL_EXISTS"));
  }

  @Test
  void create_invalidFields_returnsBadRequest() throws Exception {
    api.post(
            admin,
            Map.of("email", "not-an-email", "fullName", "Lan", "temporaryPassword", PASSWORD),
            USERS)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("email"));
    api.post(
            admin,
            Map.of("email", "a@example.com", "fullName", "Lan", "temporaryPassword", "short"),
            USERS)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("temporaryPassword"));
    // Accepted here but refused by Keycloak's own rules for names.
    api.post(
            admin,
            Map.of("email", "a@example.com", "fullName", "<b>Lan", "temporaryPassword", PASSWORD),
            USERS)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));
  }

  @Test
  void disableThenEnable_account_controlsTheLogin() throws Exception {
    String email = "instructor2@learning.example";
    var first = login.asDemoUser(email);
    assertThat(first.status()).isEqualTo(HttpStatus.OK);
    String id = api.read(api.getWithToken(first.accessToken(), USERS + "/me"), "/data/userId");

    api.post(admin, null, USERS + "/{id}/disable", id)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("DISABLED"));
    assertThat(login.asDemoUser(email).error()).isEqualTo("Account disabled");
    api.post(admin, null, USERS + "/{id}/disable", id)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("USER_STATUS_CONFLICT"));

    api.post(admin, null, USERS + "/{id}/enable", id)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    var second = login.asDemoUser(email);
    assertThat(second.status()).isEqualTo(HttpStatus.OK);
    // The change of the account state must not touch the name, the email or the role.
    api.getWithToken(second.accessToken(), USERS + "/me")
        .andExpect(jsonPath("$.data.fullName").value("Lê Minh Đức"))
        .andExpect(jsonPath("$.data.email").value(email))
        .andExpect(jsonPath("$.data.role").value("INSTRUCTOR"));
    api.post(admin, null, USERS + "/{id}/enable", id).andExpect(status().isConflict());
  }

  @Test
  void disable_ownAccount_returnsUnprocessable() throws Exception {
    api.post(admin, null, USERS + "/{id}/disable", admin.id())
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.errorCode").value("USER_CANNOT_DISABLE_SELF"));
  }

  @Test
  void unknownUser_returnsNotFound() throws Exception {
    UUID unknown = UUID.randomUUID();

    api.get(admin, USERS + "/{id}", unknown)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("USER_NOT_FOUND"));
    api.post(admin, null, USERS + "/{id}/disable", unknown).andExpect(status().isNotFound());
    api.post(admin, null, USERS + "/{id}/enable", unknown).andExpect(status().isNotFound());
  }

  @Test
  void search_byNameWithoutAccents_appliesFilters() throws Exception {
    String marker = UUID.randomUUID().toString();
    User student = new User(Role.STUDENT, UUID.randomUUID(), "Đỗ Hồng " + marker, marker + "@a.vn");
    api.get(student, USERS + "/me").andExpect(status().isOk());

    api.get(admin, USERS + "?q=do hong " + marker + "&role=STUDENT&status=ACTIVE")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data", hasSize(1)))
        .andExpect(jsonPath("$.data[0].userId").value(student.id().toString()));
    api.get(admin, USERS + "?q=" + marker + "@A.VN").andExpect(jsonPath("$.data", hasSize(1)));
    api.get(admin, USERS + "?q=" + marker + "&role=ADMIN")
        .andExpect(jsonPath("$.data", hasSize(0)));
    api.get(admin, USERS + "?sort=email").andExpect(status().isBadRequest());
  }

  private ResultActions create(String email) throws Exception {
    return api.post(
        admin,
        Map.of("email", email, "fullName", "Trần Thị Lan", "temporaryPassword", PASSWORD),
        USERS);
  }

  private int statusOfMine(User user) {
    try {
      return api.get(user, USERS + "/me").andReturn().getResponse().getStatus();
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }
}
