package com.learning.assessment.feature.assessment.entity;

import com.learning.assessment.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "question_options")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuestionOption extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "question_id", updatable = false)
  private Question question;

  @Column(nullable = false, updatable = false, length = 1000)
  private String content;

  @Column(name = "is_correct", nullable = false, updatable = false)
  private boolean correct;

  @Column(nullable = false, updatable = false)
  private int sortOrder;

  static QuestionOption create(Question question, String content, boolean correct, int sortOrder) {
    QuestionOption option = new QuestionOption();
    option.question = question;
    option.content = content;
    option.correct = correct;
    option.sortOrder = sortOrder;
    return option;
  }
}
