package com.learning.user.feature.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(max = 200) String fullName,
    @NotNull @Size(min = 12, max = 128) String temporaryPassword) {

  /** Without the password, because request objects may end up in a debug log. */
  @Override
  public String toString() {
    return "CreateUserRequest[temporaryPassword=hidden]";
  }
}
