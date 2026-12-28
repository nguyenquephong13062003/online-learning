package com.learning.user.feature.user.controller;

import com.learning.user.common.persistence.PageQuery;
import com.learning.user.common.response.ApiResponse;
import com.learning.user.feature.user.dto.CreateUserRequest;
import com.learning.user.feature.user.dto.UserResponse;
import com.learning.user.feature.user.dto.UserSearchRequest;
import com.learning.user.feature.user.service.ProfileService;
import com.learning.user.feature.user.service.UserService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;
  private final ProfileService profileService;

  @GetMapping("/me")
  public ApiResponse<UserResponse> getMine() {
    return ApiResponse.of(profileService.getMine());
  }

  @GetMapping
  public ApiResponse<List<UserResponse>> search(
      @Valid UserSearchRequest request, @Valid PageQuery page) {
    return ApiResponse.of(userService.search(request, page));
  }

  @GetMapping("/{userId}")
  public ApiResponse<UserResponse> getById(@PathVariable UUID userId) {
    return ApiResponse.of(userService.getById(userId));
  }

  @PostMapping
  public ResponseEntity<ApiResponse<UserResponse>> create(
      @Valid @RequestBody CreateUserRequest request) {
    UserResponse user = userService.createInstructor(request);
    return ResponseEntity.created(URI.create("/api/v1/users/" + user.userId()))
        .body(ApiResponse.of(user));
  }

  @PostMapping("/{userId}/disable")
  public ApiResponse<UserResponse> disable(@PathVariable UUID userId) {
    return ApiResponse.of(userService.disable(userId));
  }

  @PostMapping("/{userId}/enable")
  public ApiResponse<UserResponse> enable(@PathVariable UUID userId) {
    return ApiResponse.of(userService.enable(userId));
  }
}
