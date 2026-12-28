package com.learning.user.feature.user.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.learning.user.common.exception.BusinessException;
import com.learning.user.common.exception.CommonErrorCode;
import com.learning.user.common.security.CurrentUser;
import com.learning.user.feature.user.client.KeycloakAccountClient;
import com.learning.user.feature.user.dto.CreateUserRequest;
import com.learning.user.feature.user.entity.User;
import com.learning.user.feature.user.entity.UserRole;
import com.learning.user.feature.user.mapper.UserMapper;
import com.learning.user.feature.user.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

  private static final UUID USER_ID = UUID.randomUUID();

  @Mock private UserRepository userRepository;
  @Mock private KeycloakAccountClient accountClient;
  @Mock private CurrentUser currentUser;
  private UserService userService;

  @BeforeEach
  void setUp() {
    userService =
        new UserService(
            userRepository, Mappers.getMapper(UserMapper.class), accountClient, currentUser);
  }

  @Test
  void createInstructor_profileCannotBeSaved_deletesTheNewAccount() {
    var request = new CreateUserRequest("lan@example.com", "Trần Thị Lan", "temporary-pass");
    given(accountClient.createInstructor("lan@example.com", "Trần Thị Lan", "temporary-pass"))
        .willReturn(USER_ID);
    given(userRepository.save(any())).willThrow(new DataIntegrityViolationException("email"));

    assertThatThrownBy(() -> userService.createInstructor(request))
        .isInstanceOf(DataIntegrityViolationException.class);

    verify(accountClient).deleteQuietly(USER_ID);
  }

  @Test
  void disable_keycloakIsDown_leavesTheProfileActive() {
    given(currentUser.id()).willReturn(UUID.randomUUID());
    given(userRepository.findByKeycloakUserId(USER_ID))
        .willReturn(
            Optional.of(
                User.create(USER_ID, "lan@example.com", "Trần Thị Lan", UserRole.INSTRUCTOR)));
    willThrow(new BusinessException(CommonErrorCode.DEPENDENCY_UNAVAILABLE))
        .given(accountClient)
        .disable(USER_ID);

    assertThatThrownBy(() -> userService.disable(USER_ID)).isInstanceOf(BusinessException.class);

    verify(userRepository, never()).save(any());
  }
}
