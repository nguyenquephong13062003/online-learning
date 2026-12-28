package com.learning.assessment.feature.assessment.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Collections;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AttemptTest {

  @ParameterizedTest
  @CsvSource({
    "7, 10, 70, 70.00, true",
    "6, 10, 70, 60.00, false",
    "2, 3, 67, 66.67, false",
    "1, 3, 33, 33.33, true",
    "0, 1, 1, 0.00, false",
    "100, 100, 100, 100.00, true"
  })
  void grade_comparesTheExactShareWithThePassScore(
      int correct, int total, int passScore, String score, boolean passed) {
    Assessment assessment =
        Assessment.create(UUID.randomUUID(), UUID.randomUUID(), "Cuối khóa", passScore, 1);
    var chosen =
        IntStream.range(0, total).mapToObj(i -> chooseOption(assessment, i < correct)).toList();

    Attempt attempt =
        Attempt.grade(
            assessment,
            EnrollmentSnapshot.create(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()),
            1,
            total,
            chosen,
            Instant.EPOCH);

    assertThat(attempt.getScore()).isEqualTo(score);
    assertThat(attempt.isPassed()).isEqualTo(passed);
    assertThat(attempt.getAnswers()).hasSize(total);
    assertThat(
            Collections.frequency(
                attempt.getAnswers().stream().map(AttemptAnswer::isCorrect).toList(), true))
        .isEqualTo(correct);
  }

  private static QuestionOption chooseOption(Assessment assessment, boolean correct) {
    Question question = Question.create(assessment, "Câu hỏi", 1);
    question.addOption("Phương án", correct);
    return question.getOptions().getFirst();
  }
}
