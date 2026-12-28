package com.learning.assessment.feature.assessment.service;

import com.learning.assessment.common.exception.BusinessException;
import com.learning.assessment.common.persistence.PageQuery;
import com.learning.assessment.common.security.AnyUser;
import com.learning.assessment.common.security.CurrentUser;
import com.learning.assessment.common.security.InstructorOnly;
import com.learning.assessment.common.security.Role;
import com.learning.assessment.feature.assessment.client.CourseApi;
import com.learning.assessment.feature.assessment.client.CourseClient;
import com.learning.assessment.feature.assessment.dto.AssessmentResponse;
import com.learning.assessment.feature.assessment.dto.AssessmentResultResponse;
import com.learning.assessment.feature.assessment.dto.AssessmentSearchRequest;
import com.learning.assessment.feature.assessment.dto.AssessmentSummaryResponse;
import com.learning.assessment.feature.assessment.dto.CreateAssessmentRequest;
import com.learning.assessment.feature.assessment.dto.UpdateAssessmentRequest;
import com.learning.assessment.feature.assessment.entity.Assessment;
import com.learning.assessment.feature.assessment.exception.AssessmentErrorCode;
import com.learning.assessment.feature.assessment.mapper.AssessmentMapper;
import com.learning.assessment.feature.assessment.repository.AssessmentRepository;
import com.learning.assessment.feature.assessment.repository.AssessmentSpecifications;
import com.learning.assessment.feature.assessment.repository.AttemptRepository;
import com.learning.assessment.feature.assessment.repository.AttemptTotals;
import com.learning.assessment.feature.assessment.repository.QuestionCount;
import com.learning.assessment.feature.assessment.repository.QuestionRepository;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssessmentService {

  private static final Set<String> SORTABLE = Set.of("createdAt", "title");

  private final AssessmentRepository assessmentRepository;
  private final QuestionRepository questionRepository;
  private final AttemptRepository attemptRepository;
  private final AssessmentMapper assessmentMapper;
  private final CourseClient courseClient;
  private final CurrentUser currentUser;
  private final Clock clock;

  /** Asks course-service first, so that no transaction stays open during the call. */
  @InstructorOnly
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  public AssessmentResponse create(CreateAssessmentRequest request) {
    CourseApi.Course course =
        courseClient
            .findCourse(request.courseId())
            .filter(found -> currentUser.id().equals(found.instructorId()))
            .filter(found -> !found.isArchived())
            .orElseThrow(
                () -> new BusinessException(AssessmentErrorCode.ASSESSMENT_COURSE_INVALID));
    Assessment assessment =
        Assessment.create(
            course.id(),
            course.instructorId(),
            request.title(),
            request.passScore(),
            request.maxAttempts());
    try {
      // The repository saves in a transaction of its own.
      Assessment saved = assessmentRepository.save(assessment);
      log.info("Assessment {} created for course {}", saved.getId(), saved.getCourseId());
      return assessmentMapper.toResponse(saved, List.of(), null, true);
    } catch (DataIntegrityViolationException ex) {
      // One assessment per course, guarded by the unique constraint.
      throw new BusinessException(AssessmentErrorCode.ASSESSMENT_EXISTS);
    }
  }

  @InstructorOnly
  @Transactional
  public AssessmentResponse update(UUID id, UpdateAssessmentRequest request) {
    Assessment assessment = findForChange(id);
    assessment.requireVersion(request.version());
    assessment.changeDetails(request.title(), request.passScore(), request.maxAttempts());
    return toInstructorResponse(assessmentRepository.saveAndFlush(assessment));
  }

  @InstructorOnly
  @Transactional
  public AssessmentResponse publish(UUID id) {
    Assessment assessment = findForChange(id);
    assessment.publish(questionRepository.countByAssessmentId(id), clock.instant());
    log.info("Assessment {} published", id);
    return toInstructorResponse(assessmentRepository.saveAndFlush(assessment));
  }

  @AnyUser
  public Page<AssessmentSummaryResponse> search(AssessmentSearchRequest request, PageQuery page) {
    List<Specification<Assessment>> filters = new ArrayList<>();
    dataScope().ifPresent(filters::add);
    if (request.courseId() != null) {
      filters.add(AssessmentSpecifications.inCourse(request.courseId()));
    }
    if (request.status() != null) {
      filters.add(AssessmentSpecifications.hasStatus(request.status()));
    }
    Page<Assessment> found =
        assessmentRepository.findAll(
            Specification.allOf(filters),
            page.toPageable(SORTABLE, Sort.by("createdAt").descending()));
    Map<UUID, Long> questionCounts =
        questionRepository.countByAssessmentIds(found.map(Assessment::getId).toList()).stream()
            .collect(Collectors.toMap(QuestionCount::assessmentId, QuestionCount::questionCount));
    return found.map(assessment ->
        assessmentMapper.toSummary(
            assessment, questionCounts.getOrDefault(assessment.getId(), 0L)));
  }

  /** Students get the questions without the correct answers, and their own result. */
  @AnyUser
  public AssessmentResponse getById(UUID id) {
    List<Specification<Assessment>> conditions = new ArrayList<>();
    conditions.add(AssessmentSpecifications.hasId(id));
    dataScope().ifPresent(conditions::add);
    Assessment assessment =
        assessmentRepository
            .findOne(Specification.allOf(conditions))
            .orElseThrow(AssessmentService::notFound);
    if (currentUser.hasRole(Role.STUDENT)) {
      return assessmentMapper.toResponse(
          assessment, questionRepository.findWithOptions(id), resultOfCurrentUser(id), false);
    }
    return toInstructorResponse(assessment);
  }

  private AssessmentResultResponse resultOfCurrentUser(UUID assessmentId) {
    AttemptTotals totals = attemptRepository.sumUp(assessmentId, currentUser.id());
    return new AssessmentResultResponse(
        totals.attemptCount(), totals.bestScore(), totals.passedCount() > 0);
  }

  private AssessmentResponse toInstructorResponse(Assessment assessment) {
    return assessmentMapper.toResponse(
        assessment, questionRepository.findWithOptions(assessment.getId()), null, true);
  }

  private Assessment findForChange(UUID id) {
    return assessmentRepository
        .findForChange(id, currentUser.id())
        .orElseThrow(AssessmentService::notFound);
  }

  /** Empty for administrators, who see every assessment. */
  private Optional<Specification<Assessment>> dataScope() {
    if (currentUser.hasRole(Role.ADMIN)) {
      return Optional.empty();
    }
    return Optional.of(
        currentUser.hasRole(Role.INSTRUCTOR)
            ? AssessmentSpecifications.ofInstructor(currentUser.id())
            : AssessmentSpecifications.openToStudent(currentUser.id()));
  }

  private static BusinessException notFound() {
    return new BusinessException(AssessmentErrorCode.ASSESSMENT_NOT_FOUND);
  }
}
