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
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A multiple choice question with exactly one correct option. */
@Entity
@Table(name = "questions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Question extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "assessment_id", updatable = false)
  private Assessment assessment;

  @Column(nullable = false, length = 2000)
  private String content;

  @Column(nullable = false)
  private int sortOrder;

  @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("sortOrder")
  private List<QuestionOption> options = new ArrayList<>();

  public static Question create(Assessment assessment, String content, int sortOrder) {
    assessment.requireDraft();
    Question question = new Question();
    question.assessment = assessment;
    question.content = content;
    question.sortOrder = sortOrder;
    return question;
  }

  /** Changing only the options must raise the version too, so the record is always marked. */
  public void changeDetails(String newContent, int newSortOrder, Instant now) {
    assessment.requireDraft();
    content = newContent;
    sortOrder = newSortOrder;
    markChanged(now);
  }

  public void addOption(String optionContent, boolean correct) {
    options.add(QuestionOption.create(this, optionContent, correct, options.size() + 1));
  }

  public void removeOptions() {
    options.clear();
  }

  public List<QuestionOption> getOptions() {
    return Collections.unmodifiableList(options);
  }
}
