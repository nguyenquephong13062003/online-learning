package com.learning.user.feature.user.dto;

import com.learning.user.feature.user.entity.UserRole;
import com.learning.user.feature.user.entity.UserStatus;
import jakarta.validation.constraints.Size;

public record UserSearchRequest(
    @Size(min = 1, max = 100) String q, UserRole role, UserStatus status) {}
