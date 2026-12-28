package com.learning.user.feature.user.exception;

import com.learning.user.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.http.HttpStatus;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum UserErrorCode implements ErrorCode {
  USER_NOT_FOUND(HttpStatus.NOT_FOUND),
  USER_EMAIL_EXISTS(HttpStatus.CONFLICT),
  USER_STATUS_CONFLICT(HttpStatus.CONFLICT),
  USER_CANNOT_DISABLE_SELF(HttpStatus.UNPROCESSABLE_CONTENT);

  private final HttpStatus status;
}
