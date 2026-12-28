package com.learning.progress.feature.progress.entity;

import com.learning.progress.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One finished lesson. A unique constraint makes sure that it is never counted twice. */
@Entity
@Table(name = "lesson_completions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LessonCompletion extends BaseEntity {

  @Column(nullable = false, updatable = false)
  private UUID courseProgressId;

  @Column(nullable = false, updatable = false)
  private UUID lessonId;

  @Column(nullable = false, updatable = false)
  private Instant completedAt;

  public static LessonCompletion create(UUID courseProgressId, UUID lessonId, Instant now) {
    LessonCompletion completion = new LessonCompletion();
    completion.courseProgressId = courseProgressId;
    completion.lessonId = lessonId;
    completion.completedAt = now;
    return completion;
  }
}
