package com.learning.user.feature.user.service;

import com.learning.user.common.security.AnyUser;
import com.learning.user.common.security.CurrentUser;
import com.learning.user.common.security.Role;
import com.learning.user.feature.user.dto.UserResponse;
import com.learning.user.feature.user.entity.User;
import com.learning.user.feature.user.entity.UserRole;
import com.learning.user.feature.user.mapper.UserMapper;
import com.learning.user.feature.user.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

/** The caller's own profile, created and refreshed from the token. */
@Service
@RequiredArgsConstructor
public class ProfileService {

  private final UserRepository userRepository;
  private final UserMapper userMapper;
  private final CurrentUser currentUser;

  @AnyUser
  public UserResponse getMine() {
    try {
      return userMapper.toResponse(synchronizeProfile());
    } catch (DataIntegrityViolationException | OptimisticLockingFailureException ex) {
      // Another request of the same person saved the profile first; now it can be read.
      return userMapper.toResponse(synchronizeProfile());
    }
  }

  /** Each repository call is its own transaction, so a refused insert can be tried again. */
  private User synchronizeProfile() {
    UUID userId = currentUser.id();
    String email = currentUser.email();
    String fullName = currentUser.displayName();
    UserRole role = role();
    Optional<User> known = userRepository.findByKeycloakUserId(userId);
    User user = known.orElseGet(() -> User.create(userId, email, fullName, role));
    user.copyFromAccount(email, fullName, role);
    return userRepository.save(user);
  }

  private UserRole role() {
    if (currentUser.hasRole(Role.ADMIN)) {
      return UserRole.ADMIN;
    }
    return currentUser.hasRole(Role.INSTRUCTOR) ? UserRole.INSTRUCTOR : UserRole.STUDENT;
  }
}
