package com.learning.assessment.feature.assessment.mapper;

import com.learning.assessment.feature.assessment.dto.AssessmentResponse;
import com.learning.assessment.feature.assessment.dto.AssessmentResultResponse;
import com.learning.assessment.feature.assessment.dto.AssessmentSummaryResponse;
import com.learning.assessment.feature.assessment.dto.AttemptAnswerResponse;
import com.learning.assessment.feature.assessment.dto.AttemptResponse;
import com.learning.assessment.feature.assessment.dto.AttemptSummaryResponse;
import com.learning.assessment.feature.assessment.dto.QuestionOptionResponse;
import com.learning.assessment.feature.assessment.dto.QuestionResponse;
import com.learning.assessment.feature.assessment.entity.Assessment;
import com.learning.assessment.feature.assessment.entity.Attempt;
import com.learning.assessment.feature.assessment.entity.AttemptAnswer;
import com.learning.assessment.feature.assessment.entity.Question;
import com.learning.assessment.feature.assessment.entity.QuestionOption;
import java.util.List;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Every method that could reveal a correct answer makes the caller decide about it. */
@Mapper
public interface AssessmentMapper {

  AssessmentSummaryResponse toSummary(Assessment assessment, long questionCount);

  AssessmentResponse toResponse(
      Assessment assessment,
      List<Question> questions,
      AssessmentResultResponse myResult,
      @Context boolean showCorrect);

  QuestionResponse toResponse(Question question, @Context boolean showCorrect);

  default QuestionOptionResponse toResponse(QuestionOption option, @Context boolean showCorrect) {
    return new QuestionOptionResponse(
        option.getId(), option.getContent(), showCorrect ? option.isCorrect() : null);
  }

  @Mapping(target = "assessmentId", source = "assessment.id")
  @Mapping(target = "courseId", source = "assessment.courseId")
  AttemptSummaryResponse toSummary(Attempt attempt);

  @Mapping(target = "assessmentId", source = "assessment.id")
  @Mapping(target = "courseId", source = "assessment.courseId")
  AttemptResponse toResponse(Attempt attempt, @Context boolean showCorrect);

  default AttemptAnswerResponse toResponse(AttemptAnswer answer, @Context boolean showCorrect) {
    return new AttemptAnswerResponse(
        answer.getQuestionId(),
        answer.getQuestionOptionId(),
        showCorrect ? answer.isCorrect() : null);
  }
}
