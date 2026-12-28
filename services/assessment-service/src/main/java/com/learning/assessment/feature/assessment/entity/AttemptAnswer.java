package com.learning.assessment.feature.assessment.entity;

import com.learning.assessment.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "attempt_answers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AttemptAnswer extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "attempt_id", updatable = false)
  private Attempt attempt;

  @Column(nullable = false, updatable = false)
  private UUID questionId;

  @Column(nullable = false, updatable = false)
  private UUID questionOptionId;

  @Column(name = "is_correct", nullable = false, updatable = false)
  private boolean correct;

  static AttemptAnswer create(Attempt attempt, QuestionOption chosen) {
    AttemptAnswer answer = new AttemptAnswer();
    answer.attempt = attempt;
    answer.questionId = chosen.getQuestion().getId();
    answer.questionOptionId = chosen.getId();
    answer.correct = chosen.isCorrect();
    return answer;
  }
}
