package com.learning.enrollment.feature.enrollment.exception;

import com.learning.enrollment.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.http.HttpStatus;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum EnrollmentErrorCode implements ErrorCode {
  ENROLLMENT_NOT_FOUND(HttpStatus.NOT_FOUND),
  ENROLLMENT_EXISTS(HttpStatus.CONFLICT),
  ENROLLMENT_STATUS_CONFLICT(HttpStatus.CONFLICT),
  ENROLLMENT_COURSE_NOT_OPEN(HttpStatus.UNPROCESSABLE_CONTENT);

  private final HttpStatus status;
}
