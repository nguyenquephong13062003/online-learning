package com.learning.assessment.feature.assessment.entity;

import com.learning.assessment.common.exception.BusinessException;
import com.learning.assessment.common.persistence.BaseEntity;
import com.learning.assessment.feature.assessment.exception.AssessmentErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** The final test of one course. Once published it never changes, so everybody gets the same. */
@Entity
@Table(name = "assessments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Assessment extends BaseEntity {

  public static final int DEFAULT_PASS_SCORE = 70;
  public static final int DEFAULT_MAX_ATTEMPTS = 3;

  @Column(nullable = false, updatable = false)
  private UUID courseId;

  @Column(nullable = false, updatable = false)
  private UUID instructorId;

  @Column(nullable = false, length = 200)
  private String title;

  @Column(nullable = false)
  private int passScore;

  @Column(nullable = false)
  private int maxAttempts;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private AssessmentStatus status;

  private Instant publishedAt;

  public static Assessment create(
      UUID courseId, UUID instructorId, String title, Integer passScore, Integer maxAttempts) {
    Assessment assessment = new Assessment();
    assessment.courseId = courseId;
    assessment.instructorId = instructorId;
    assessment.title = title;
    assessment.passScore = passScore == null ? DEFAULT_PASS_SCORE : passScore;
    assessment.maxAttempts = maxAttempts == null ? DEFAULT_MAX_ATTEMPTS : maxAttempts;
    assessment.status = AssessmentStatus.DRAFT;
    return assessment;
  }

  public void changeDetails(String newTitle, int newPassScore, int newMaxAttempts) {
    requireDraft();
    title = newTitle;
    passScore = newPassScore;
    maxAttempts = newMaxAttempts;
  }

  public void publish(long questionCount, Instant now) {
    requireDraft();
    if (questionCount == 0) {
      throw new BusinessException(AssessmentErrorCode.ASSESSMENT_EMPTY);
    }
    status = AssessmentStatus.PUBLISHED;
    publishedAt = now;
  }

  public void requireDraft() {
    if (status != AssessmentStatus.DRAFT) {
      throw new BusinessException(AssessmentErrorCode.ASSESSMENT_LOCKED);
    }
  }
}
