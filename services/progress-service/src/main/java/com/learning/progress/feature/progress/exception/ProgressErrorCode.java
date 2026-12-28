package com.learning.progress.feature.progress.exception;

import com.learning.progress.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.http.HttpStatus;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum ProgressErrorCode implements ErrorCode {
  COURSE_PROGRESS_NOT_FOUND(HttpStatus.NOT_FOUND),
  ENROLLMENT_NOT_ACTIVE(HttpStatus.CONFLICT),
  LESSON_NOT_IN_COURSE(HttpStatus.UNPROCESSABLE_CONTENT);

  private final HttpStatus status;
}
