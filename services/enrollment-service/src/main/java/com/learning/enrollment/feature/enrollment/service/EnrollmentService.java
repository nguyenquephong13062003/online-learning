package com.learning.enrollment.feature.enrollment.service;

import com.learning.enrollment.common.exception.BusinessException;
import com.learning.enrollment.common.persistence.PageQuery;
import com.learning.enrollment.common.security.AnyUser;
import com.learning.enrollment.common.security.CurrentUser;
import com.learning.enrollment.common.security.Role;
import com.learning.enrollment.common.security.StudentOnly;
import com.learning.enrollment.feature.enrollment.client.CourseApi;
import com.learning.enrollment.feature.enrollment.client.CourseClient;
import com.learning.enrollment.feature.enrollment.dto.CreateEnrollmentRequest;
import com.learning.enrollment.feature.enrollment.dto.EnrollmentResponse;
import com.learning.enrollment.feature.enrollment.dto.EnrollmentResult;
import com.learning.enrollment.feature.enrollment.dto.EnrollmentSearchRequest;
import com.learning.enrollment.feature.enrollment.entity.Enrollment;
import com.learning.enrollment.feature.enrollment.entity.Enrollment.CourseInfo;
import com.learning.enrollment.feature.enrollment.exception.EnrollmentErrorCode;
import com.learning.enrollment.feature.enrollment.mapper.EnrollmentMapper;
import com.learning.enrollment.feature.enrollment.messaging.EnrollmentEventPublisher;
import com.learning.enrollment.feature.enrollment.repository.EnrollmentRepository;
import com.learning.enrollment.feature.enrollment.repository.EnrollmentSpecifications;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {

  private static final Set<String> SORTABLE = Set.of("enrolledAt", "studentName");

  private final EnrollmentRepository enrollmentRepository;
  private final EnrollmentMapper enrollmentMapper;
  private final EnrollmentEventPublisher eventPublisher;
  private final CourseClient courseClient;
  private final CurrentUser currentUser;
  private final TransactionOperations transactions;
  private final Clock clock;

  /** Asks course-service first, so that no transaction stays open during the call. */
  @StudentOnly
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  public EnrollmentResult enroll(CreateEnrollmentRequest request) {
    CourseApi.Course course =
        courseClient
            .findCourse(request.courseId())
            .filter(CourseApi.Course::isOpen)
            .orElseThrow(
                () -> new BusinessException(EnrollmentErrorCode.ENROLLMENT_COURSE_NOT_OPEN));
    try {
      return transactions.execute(status -> save(course));
    } catch (DataIntegrityViolationException ex) {
      // A second request of the same student was faster; the unique constraint refused this one.
      throw new BusinessException(EnrollmentErrorCode.ENROLLMENT_EXISTS);
    }
  }

  @StudentOnly
  @Transactional
  public EnrollmentResponse cancel(UUID id) {
    Enrollment enrollment =
        enrollmentRepository
            .findForChangeByStudent(id, currentUser.id())
            .orElseThrow(EnrollmentService::notFound);
    enrollment.cancel(clock.instant());
    eventPublisher.statusChanged(enrollment);
    log.info("Enrollment {} cancelled", id);
    return enrollmentMapper.toResponse(enrollment);
  }

  @AnyUser
  public Page<EnrollmentResponse> search(EnrollmentSearchRequest request, PageQuery page) {
    List<Specification<Enrollment>> filters = new ArrayList<>();
    dataScope().ifPresent(filters::add);
    if (request.courseId() != null) {
      filters.add(EnrollmentSpecifications.inCourse(request.courseId()));
    }
    if (request.studentId() != null) {
      filters.add(EnrollmentSpecifications.ofStudent(request.studentId()));
    }
    if (request.status() != null) {
      filters.add(EnrollmentSpecifications.hasStatus(request.status()));
    }
    return enrollmentRepository
        .findAll(
            Specification.allOf(filters),
            page.toPageable(SORTABLE, Sort.by("enrolledAt").descending()))
        .map(enrollmentMapper::toResponse);
  }

  @AnyUser
  public EnrollmentResponse getById(UUID id) {
    List<Specification<Enrollment>> conditions = new ArrayList<>();
    conditions.add(EnrollmentSpecifications.hasId(id));
    dataScope().ifPresent(conditions::add);
    return enrollmentRepository
        .findOne(Specification.allOf(conditions))
        .map(enrollmentMapper::toResponse)
        .orElseThrow(EnrollmentService::notFound);
  }

  private EnrollmentResult save(CourseApi.Course course) {
    UUID studentId = currentUser.id();
    String studentName = currentUser.displayName();
    Instant now = clock.instant();
    Optional<Enrollment> existing =
        enrollmentRepository.findForChangeByCourse(course.id(), studentId);
    existing.ifPresent(enrollment -> enrollment.enrollAgain(studentName, course.title(), now));
    Enrollment enrollment =
        existing.orElseGet(() ->
            enrollmentRepository.save(
                Enrollment.create(
                    studentId,
                    studentName,
                    new CourseInfo(course.id(), course.title(), course.instructorId()),
                    now)));
    eventPublisher.statusChanged(enrollment);
    log.info("Enrollment {} is {}", enrollment.getId(), enrollment.getStatus());
    return new EnrollmentResult(enrollmentMapper.toResponse(enrollment), existing.isEmpty());
  }

  /** Empty for administrators, who see every enrollment. */
  private Optional<Specification<Enrollment>> dataScope() {
    if (currentUser.hasRole(Role.ADMIN)) {
      return Optional.empty();
    }
    return Optional.of(
        currentUser.hasRole(Role.INSTRUCTOR)
            ? EnrollmentSpecifications.ofInstructor(currentUser.id())
            : EnrollmentSpecifications.ofStudent(currentUser.id()));
  }

  private static BusinessException notFound() {
    return new BusinessException(EnrollmentErrorCode.ENROLLMENT_NOT_FOUND);
  }
}
