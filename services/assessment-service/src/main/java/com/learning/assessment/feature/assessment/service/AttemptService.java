package com.learning.assessment.feature.assessment.service;

import com.learning.assessment.common.exception.BusinessException;
import com.learning.assessment.common.persistence.PageQuery;
import com.learning.assessment.common.security.AnyUser;
import com.learning.assessment.common.security.CurrentUser;
import com.learning.assessment.common.security.Role;
import com.learning.assessment.common.security.StudentOnly;
import com.learning.assessment.feature.assessment.dto.AttemptAnswerRequest;
import com.learning.assessment.feature.assessment.dto.AttemptResponse;
import com.learning.assessment.feature.assessment.dto.AttemptSearchRequest;
import com.learning.assessment.feature.assessment.dto.AttemptSummaryResponse;
import com.learning.assessment.feature.assessment.dto.SubmitAttemptRequest;
import com.learning.assessment.feature.assessment.entity.Assessment;
import com.learning.assessment.feature.assessment.entity.Attempt;
import com.learning.assessment.feature.assessment.entity.EnrollmentSnapshot;
import com.learning.assessment.feature.assessment.entity.Question;
import com.learning.assessment.feature.assessment.entity.QuestionOption;
import com.learning.assessment.feature.assessment.exception.AssessmentErrorCode;
import com.learning.assessment.feature.assessment.mapper.AssessmentMapper;
import com.learning.assessment.feature.assessment.messaging.AssessmentEventPublisher;
import com.learning.assessment.feature.assessment.repository.AssessmentRepository;
import com.learning.assessment.feature.assessment.repository.AttemptRepository;
import com.learning.assessment.feature.assessment.repository.AttemptSpecifications;
import com.learning.assessment.feature.assessment.repository.EnrollmentSnapshotRepository;
import com.learning.assessment.feature.assessment.repository.QuestionRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttemptService {

  private static final Set<String> SORTABLE = Set.of("submittedAt", "score");

  private final AssessmentRepository assessmentRepository;
  private final QuestionRepository questionRepository;
  private final AttemptRepository attemptRepository;
  private final EnrollmentSnapshotRepository enrollmentSnapshotRepository;
  private final AssessmentMapper assessmentMapper;
  private final AssessmentEventPublisher eventPublisher;
  private final CurrentUser currentUser;
  private final Clock clock;

  /** Sending the same request with the same key again returns the first result. */
  @StudentOnly
  @Transactional
  public AttemptResponse submit(
      UUID assessmentId, String idempotencyKey, SubmitAttemptRequest request) {
    Assessment assessment =
        assessmentRepository
            .findPublished(assessmentId)
            .orElseThrow(AttemptService::assessmentNotFound);
    EnrollmentSnapshot enrollment =
        enrollmentSnapshotRepository
            .findForSubmission(assessment.getCourseId(), currentUser.id())
            .filter(EnrollmentSnapshot::isEnrolled)
            .orElseThrow(AttemptService::assessmentNotFound);
    String requestHash = hash(assessmentId, request);
    Optional<Attempt> earlier =
        attemptRepository.findByStudentIdAndIdempotencyKey(currentUser.id(), idempotencyKey);
    if (earlier.isPresent()) {
      return repeat(earlier.get(), requestHash);
    }
    long used = attemptRepository.countByAssessmentIdAndStudentId(assessmentId, currentUser.id());
    if (used >= assessment.getMaxAttempts()) {
      throw new BusinessException(AssessmentErrorCode.ATTEMPT_LIMIT_REACHED);
    }
    List<Question> questions = questionRepository.findWithOptions(assessmentId);
    Attempt attempt =
        Attempt.grade(
            assessment,
            enrollment,
            Math.toIntExact(used + 1),
            questions.size(),
            chosenOptions(questions, request.answers()),
            clock.instant());
    attempt.rememberRequest(idempotencyKey, requestHash);
    attemptRepository.save(attempt);
    eventPublisher.graded(attempt, enrollment.getCourseTitle());
    log.info(
        "Attempt {} of assessment {} graded, passed: {}",
        attempt.getId(),
        assessmentId,
        attempt.isPassed());
    return assessmentMapper.toResponse(attempt, false);
  }

  @AnyUser
  public Page<AttemptSummaryResponse> search(AttemptSearchRequest request, PageQuery page) {
    List<Specification<Attempt>> filters = new ArrayList<>();
    dataScope().ifPresent(filters::add);
    if (request.assessmentId() != null) {
      filters.add(AttemptSpecifications.ofAssessment(request.assessmentId()));
    }
    if (request.courseId() != null) {
      filters.add(AttemptSpecifications.inCourse(request.courseId()));
    }
    if (request.studentId() != null) {
      filters.add(AttemptSpecifications.ofStudent(request.studentId()));
    }
    if (request.passed() != null) {
      filters.add(AttemptSpecifications.isPassed(request.passed()));
    }
    return attemptRepository
        .findAll(
            Specification.allOf(filters),
            page.toPageable(SORTABLE, Sort.by("submittedAt").descending()))
        .map(assessmentMapper::toSummary);
  }

  /** Students see which options they chose, but not which of them were correct. */
  @AnyUser
  public AttemptResponse getById(UUID id) {
    List<Specification<Attempt>> conditions = new ArrayList<>();
    conditions.add(AttemptSpecifications.hasId(id));
    dataScope().ifPresent(conditions::add);
    return attemptRepository
        .findOne(Specification.allOf(conditions))
        .map(attempt -> assessmentMapper.toResponse(attempt, !currentUser.hasRole(Role.STUDENT)))
        .orElseThrow(() -> new BusinessException(AssessmentErrorCode.ATTEMPT_NOT_FOUND));
  }

  private AttemptResponse repeat(Attempt attempt, String requestHash) {
    if (!attempt.getRequestHash().equals(requestHash)) {
      throw new BusinessException(AssessmentErrorCode.IDEMPOTENCY_KEY_REUSED);
    }
    log.info("Attempt {} was already graded; returning its result", attempt.getId());
    return assessmentMapper.toResponse(attempt, false);
  }

  private static List<QuestionOption> chosenOptions(
      List<Question> questions, List<AttemptAnswerRequest> answers) {
    Map<UUID, QuestionOption> options =
        questions.stream()
            .flatMap(question -> question.getOptions().stream())
            .collect(Collectors.toMap(QuestionOption::getId, Function.identity()));
    Map<UUID, QuestionOption> chosen = new LinkedHashMap<>();
    for (AttemptAnswerRequest answer : answers) {
      QuestionOption option = options.get(answer.optionId());
      if (option == null
          || !option.getQuestion().getId().equals(answer.questionId())
          || chosen.putIfAbsent(answer.questionId(), option) != null) {
        throw new BusinessException(AssessmentErrorCode.ATTEMPT_ANSWER_INVALID);
      }
    }
    return List.copyOf(chosen.values());
  }

  /** The order of the answers has no meaning, so it must not change the hash. */
  private static String hash(UUID assessmentId, SubmitAttemptRequest request) {
    String content =
        request.answers().stream()
            .map(answer -> answer.questionId() + ":" + answer.optionId())
            .sorted()
            .collect(Collectors.joining(",", assessmentId + "|", ""));
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(content.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException(ex);
    }
  }

  /** Empty for administrators, who see every attempt. */
  private Optional<Specification<Attempt>> dataScope() {
    if (currentUser.hasRole(Role.ADMIN)) {
      return Optional.empty();
    }
    return Optional.of(
        currentUser.hasRole(Role.INSTRUCTOR)
            ? AttemptSpecifications.ofInstructor(currentUser.id())
            : AttemptSpecifications.ofStudent(currentUser.id()));
  }

  private static BusinessException assessmentNotFound() {
    return new BusinessException(AssessmentErrorCode.ASSESSMENT_NOT_FOUND);
  }
}
