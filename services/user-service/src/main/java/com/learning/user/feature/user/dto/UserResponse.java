package com.learning.user.feature.user.dto;

import com.learning.user.feature.user.entity.UserRole;
import com.learning.user.feature.user.entity.UserStatus;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(
    UUID userId,
    String email,
    String fullName,
    UserRole role,
    UserStatus status,
    Instant createdAt) {}
