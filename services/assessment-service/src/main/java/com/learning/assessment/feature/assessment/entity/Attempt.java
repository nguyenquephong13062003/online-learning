package com.learning.assessment.feature.assessment.entity;

import com.learning.assessment.common.persistence.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One graded submission. It never changes afterwards. */
@Entity
@Table(name = "attempts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Attempt extends BaseEntity {

  private static final int FULL_SCORE = 100;
  private static final int SCORE_SCALE = 2;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "assessment_id", updatable = false)
  private Assessment assessment;

  @Column(nullable = false, updatable = false)
  private UUID enrollmentId;

  @Column(nullable = false, updatable = false)
  private UUID studentId;

  @Column(nullable = false, updatable = false, length = 200)
  private String studentName;

  @Column(nullable = false, updatable = false)
  private int attemptNumber;

  @Column(nullable = false, updatable = false)
  private int correctCount;

  @Column(nullable = false, updatable = false)
  private int totalQuestions;

  @Column(nullable = false, updatable = false, precision = 5, scale = 2)
  private BigDecimal score;

  @Column(nullable = false, updatable = false)
  private int passScore;

  @Column(nullable = false, updatable = false)
  private boolean passed;

  @Column(nullable = false, updatable = false)
  private Instant submittedAt;

  @Column(nullable = false, updatable = false, length = 100)
  private String idempotencyKey;

  @Column(nullable = false, updatable = false, length = 64)
  private String requestHash;

  @OneToMany(mappedBy = "attempt", cascade = CascadeType.PERSIST)
  @OrderBy("id")
  private List<AttemptAnswer> answers = new ArrayList<>();

  /** Grades the chosen options. A question without an answer counts as wrong. */
  public static Attempt grade(
      Assessment assessment,
      EnrollmentSnapshot enrollment,
      int attemptNumber,
      int totalQuestions,
      Collection<QuestionOption> chosenOptions,
      Instant now) {
    Attempt attempt = new Attempt();
    attempt.assessment = assessment;
    attempt.enrollmentId = enrollment.getEnrollmentId();
    attempt.studentId = enrollment.getStudentId();
    attempt.studentName = enrollment.getStudentName();
    attempt.attemptNumber = attemptNumber;
    attempt.totalQuestions = totalQuestions;
    attempt.passScore = assessment.getPassScore();
    attempt.submittedAt = now;
    chosenOptions.forEach(option -> attempt.answers.add(AttemptAnswer.create(attempt, option)));
    attempt.correctCount =
        Math.toIntExact(chosenOptions.stream().filter(QuestionOption::isCorrect).count());
    attempt.score =
        BigDecimal.valueOf((long) attempt.correctCount * FULL_SCORE)
            .divide(BigDecimal.valueOf(totalQuestions), SCORE_SCALE, RoundingMode.HALF_UP);
    // Compared as whole numbers, because the rounded score could cross the limit.
    attempt.passed =
        attempt.correctCount * FULL_SCORE >= attempt.passScore * attempt.totalQuestions;
    return attempt;
  }

  /** Lets the same request be recognised when the client sends it again. */
  public void rememberRequest(String key, String hash) {
    idempotencyKey = key;
    requestHash = hash;
  }

  public List<AttemptAnswer> getAnswers() {
    return Collections.unmodifiableList(answers);
  }
}
