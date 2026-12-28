package com.learning.user.feature.user.mapper;

import com.learning.user.feature.user.dto.UserResponse;
import com.learning.user.feature.user.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface UserMapper {

  @Mapping(target = "userId", source = "keycloakUserId")
  UserResponse toResponse(User user);
}
