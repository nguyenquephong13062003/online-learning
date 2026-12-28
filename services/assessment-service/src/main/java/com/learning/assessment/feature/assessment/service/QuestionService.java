package com.learning.assessment.feature.assessment.service;

import com.learning.assessment.common.exception.BusinessException;
import com.learning.assessment.common.security.CurrentUser;
import com.learning.assessment.common.security.InstructorOnly;
import com.learning.assessment.feature.assessment.dto.CreateQuestionRequest;
import com.learning.assessment.feature.assessment.dto.QuestionOptionRequest;
import com.learning.assessment.feature.assessment.dto.QuestionResponse;
import com.learning.assessment.feature.assessment.dto.UpdateQuestionRequest;
import com.learning.assessment.feature.assessment.entity.Assessment;
import com.learning.assessment.feature.assessment.entity.Question;
import com.learning.assessment.feature.assessment.exception.AssessmentErrorCode;
import com.learning.assessment.feature.assessment.mapper.AssessmentMapper;
import com.learning.assessment.feature.assessment.repository.AssessmentRepository;
import com.learning.assessment.feature.assessment.repository.QuestionRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Every change locks the assessment first, so it cannot be published in the meantime. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuestionService {

  private static final int MAX_QUESTIONS = 100;

  private final AssessmentRepository assessmentRepository;
  private final QuestionRepository questionRepository;
  private final AssessmentMapper assessmentMapper;
  private final CurrentUser currentUser;
  private final Clock clock;

  @InstructorOnly
  @Transactional
  public QuestionResponse add(UUID assessmentId, CreateQuestionRequest request) {
    Assessment assessment =
        assessmentRepository
            .findForChange(assessmentId, currentUser.id())
            .orElseThrow(() -> new BusinessException(AssessmentErrorCode.ASSESSMENT_NOT_FOUND));
    Question question = Question.create(assessment, request.content(), request.sortOrder());
    if (questionRepository.countByAssessmentId(assessmentId) >= MAX_QUESTIONS) {
      throw new BusinessException(AssessmentErrorCode.QUESTION_LIMIT_REACHED);
    }
    addOptions(question, request.options());
    return assessmentMapper.toResponse(questionRepository.save(question), true);
  }

  @InstructorOnly
  @Transactional
  public QuestionResponse update(UUID id, UpdateQuestionRequest request) {
    Question question = findForChange(id);
    question.requireVersion(request.version());
    question.changeDetails(request.content(), request.sortOrder(), clock.instant());
    question.removeOptions();
    // Deletes the old options now; otherwise two correct options would exist for a moment.
    questionRepository.flush();
    addOptions(question, request.options());
    return assessmentMapper.toResponse(questionRepository.saveAndFlush(question), true);
  }

  @InstructorOnly
  @Transactional
  public void delete(UUID id) {
    Question question = findForChange(id);
    question.getAssessment().requireDraft();
    questionRepository.delete(question);
  }

  private Question findForChange(UUID id) {
    // The question could be deleted while this request waits for the lock.
    return assessmentRepository
        .findForChangeByQuestionId(id, currentUser.id())
        .flatMap(assessment -> questionRepository.findById(id))
        .orElseThrow(() -> new BusinessException(AssessmentErrorCode.QUESTION_NOT_FOUND));
  }

  private static void addOptions(Question question, List<QuestionOptionRequest> options) {
    options.forEach(option -> question.addOption(option.content(), option.correct()));
  }
}
