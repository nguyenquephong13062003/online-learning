package com.learning.user.feature.user.service;

import com.learning.user.common.exception.BusinessException;
import com.learning.user.common.persistence.PageQuery;
import com.learning.user.common.security.AdminOnly;
import com.learning.user.common.security.CurrentUser;
import com.learning.user.feature.user.client.KeycloakAccountClient;
import com.learning.user.feature.user.dto.CreateUserRequest;
import com.learning.user.feature.user.dto.UserResponse;
import com.learning.user.feature.user.dto.UserSearchRequest;
import com.learning.user.feature.user.entity.User;
import com.learning.user.feature.user.entity.UserRole;
import com.learning.user.feature.user.entity.UserStatus;
import com.learning.user.feature.user.exception.UserErrorCode;
import com.learning.user.feature.user.mapper.UserMapper;
import com.learning.user.feature.user.repository.UserRepository;
import com.learning.user.feature.user.repository.UserSpecifications;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Account management by administrators.
 *
 * <p>Keycloak is changed first, outside any transaction. When saving the profile then fails, a
 * repeated request finishes the work, because every change in Keycloak may be repeated.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

  private static final Set<String> SORTABLE = Set.of("createdAt", "fullName");

  private final UserRepository userRepository;
  private final UserMapper userMapper;
  private final KeycloakAccountClient accountClient;
  private final CurrentUser currentUser;

  @AdminOnly
  public Page<UserResponse> search(UserSearchRequest request, PageQuery page) {
    List<Specification<User>> filters = new ArrayList<>();
    if (request.q() != null && !request.q().isBlank()) {
      filters.add(UserSpecifications.matches(request.q()));
    }
    if (request.role() != null) {
      filters.add(UserSpecifications.hasRole(request.role()));
    }
    if (request.status() != null) {
      filters.add(UserSpecifications.hasStatus(request.status()));
    }
    return userRepository
        .findAll(
            Specification.allOf(filters),
            page.toPageable(SORTABLE, Sort.by("createdAt").descending()))
        .map(userMapper::toResponse);
  }

  @AdminOnly
  public UserResponse getById(UUID userId) {
    return userMapper.toResponse(find(userId));
  }

  @AdminOnly
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  public UserResponse createInstructor(CreateUserRequest request) {
    String email = request.email().toLowerCase(Locale.ROOT);
    if (userRepository.existsByEmail(email)) {
      throw new BusinessException(UserErrorCode.USER_EMAIL_EXISTS);
    }
    String fullName = request.fullName().strip();
    UUID userId = accountClient.createInstructor(email, fullName, request.temporaryPassword());
    try {
      User user = userRepository.save(User.create(userId, email, fullName, UserRole.INSTRUCTOR));
      log.info("Instructor account {} created", userId);
      return userMapper.toResponse(user);
    } catch (RuntimeException ex) {
      accountClient.deleteQuietly(userId);
      throw ex;
    }
  }

  @AdminOnly
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  public UserResponse disable(UUID userId) {
    if (userId.equals(currentUser.id())) {
      throw new BusinessException(UserErrorCode.USER_CANNOT_DISABLE_SELF);
    }
    User user = find(userId);
    user.requireStatus(UserStatus.ACTIVE);
    accountClient.disable(userId);
    user.disable();
    log.info("Account {} disabled", userId);
    return userMapper.toResponse(userRepository.save(user));
  }

  @AdminOnly
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  public UserResponse enable(UUID userId) {
    User user = find(userId);
    user.requireStatus(UserStatus.DISABLED);
    accountClient.enable(userId);
    user.enable();
    log.info("Account {} enabled", userId);
    return userMapper.toResponse(userRepository.save(user));
  }

  private User find(UUID userId) {
    return userRepository
        .findByKeycloakUserId(userId)
        .orElseThrow(() -> new BusinessException(UserErrorCode.USER_NOT_FOUND));
  }
}
