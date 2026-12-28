package com.learning.assessment.feature.assessment.exception;

import com.learning.assessment.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.http.HttpStatus;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum AssessmentErrorCode implements ErrorCode {
  ASSESSMENT_NOT_FOUND(HttpStatus.NOT_FOUND),
  ASSESSMENT_EXISTS(HttpStatus.CONFLICT),
  ASSESSMENT_LOCKED(HttpStatus.CONFLICT),
  ASSESSMENT_COURSE_INVALID(HttpStatus.UNPROCESSABLE_CONTENT),
  ASSESSMENT_EMPTY(HttpStatus.UNPROCESSABLE_CONTENT),
  QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND),
  QUESTION_LIMIT_REACHED(HttpStatus.UNPROCESSABLE_CONTENT),
  ATTEMPT_NOT_FOUND(HttpStatus.NOT_FOUND),
  ATTEMPT_LIMIT_REACHED(HttpStatus.UNPROCESSABLE_CONTENT),
  ATTEMPT_ANSWER_INVALID(HttpStatus.UNPROCESSABLE_CONTENT),
  IDEMPOTENCY_KEY_REUSED(HttpStatus.CONFLICT);

  private final HttpStatus status;
}
