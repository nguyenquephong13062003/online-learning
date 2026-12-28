package com.learning.course.feature.course.exception;

import com.learning.course.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.http.HttpStatus;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum CourseErrorCode implements ErrorCode {
  COURSE_NOT_FOUND(HttpStatus.NOT_FOUND),
  COURSE_STATUS_CONFLICT(HttpStatus.CONFLICT),
  COURSE_STRUCTURE_LOCKED(HttpStatus.CONFLICT),
  COURSE_EMPTY(HttpStatus.UNPROCESSABLE_CONTENT),
  CHAPTER_NOT_FOUND(HttpStatus.NOT_FOUND),
  CHAPTER_NOT_EMPTY(HttpStatus.CONFLICT),
  LESSON_NOT_FOUND(HttpStatus.NOT_FOUND);

  private final HttpStatus status;
}
