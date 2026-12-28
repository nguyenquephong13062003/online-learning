package com.learning.progress.feature.progress.service;

import com.learning.progress.common.exception.BusinessException;
import com.learning.progress.common.persistence.PageQuery;
import com.learning.progress.common.security.AnyUser;
import com.learning.progress.common.security.CurrentUser;
import com.learning.progress.common.security.Role;
import com.learning.progress.common.security.StudentOnly;
import com.learning.progress.feature.progress.dto.CompleteLessonRequest;
import com.learning.progress.feature.progress.dto.CourseProgressResponse;
import com.learning.progress.feature.progress.dto.CourseProgressSearchRequest;
import com.learning.progress.feature.progress.dto.CourseProgressSummaryResponse;
import com.learning.progress.feature.progress.entity.CourseProgress;
import com.learning.progress.feature.progress.entity.LessonCompletion;
import com.learning.progress.feature.progress.exception.ProgressErrorCode;
import com.learning.progress.feature.progress.mapper.CourseProgressMapper;
import com.learning.progress.feature.progress.messaging.ProgressEventPublisher;
import com.learning.progress.feature.progress.repository.CourseLessonRepository;
import com.learning.progress.feature.progress.repository.CourseProgressRepository;
import com.learning.progress.feature.progress.repository.CourseProgressSpecifications;
import com.learning.progress.feature.progress.repository.LessonCompletionRepository;
import com.learning.progress.feature.progress.repository.LessonCount;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Progress is always counted from the finished lessons and never stored as a number. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseProgressService {

  private static final Set<String> SORTABLE = Set.of("createdAt");
  private static final int FULL = 100;

  private final CourseProgressRepository courseProgressRepository;
  private final CourseLessonRepository courseLessonRepository;
  private final LessonCompletionRepository lessonCompletionRepository;
  private final CourseProgressMapper courseProgressMapper;
  private final ProgressEventPublisher eventPublisher;
  private final CurrentUser currentUser;
  private final Clock clock;

  @AnyUser
  public Page<CourseProgressSummaryResponse> search(
      CourseProgressSearchRequest request, PageQuery page) {
    List<Specification<CourseProgress>> filters = new ArrayList<>();
    dataScope().ifPresent(filters::add);
    if (request.courseId() != null) {
      filters.add(CourseProgressSpecifications.inCourse(request.courseId()));
    }
    if (request.studentId() != null) {
      filters.add(CourseProgressSpecifications.ofStudent(request.studentId()));
    }
    Page<CourseProgress> found =
        courseProgressRepository.findAll(
            Specification.allOf(filters),
            page.toPageable(SORTABLE, Sort.by("createdAt").descending()));
    Map<UUID, Long> completed =
        toMap(
            lessonCompletionRepository.countByCourseProgressIds(
                found.map(CourseProgress::getId).toList()));
    Map<UUID, Long> totals =
        toMap(
            courseLessonRepository.countByCourseIds(
                found.stream().map(CourseProgress::getCourseId).collect(Collectors.toSet())));
    return found.map(progress -> {
      long done = completed.getOrDefault(progress.getId(), 0L);
      long total = totals.getOrDefault(progress.getCourseId(), 0L);
      return courseProgressMapper.toSummary(progress, done, total, percent(done, total));
    });
  }

  @AnyUser
  public CourseProgressResponse getByEnrollment(UUID enrollmentId) {
    List<Specification<CourseProgress>> conditions = new ArrayList<>();
    conditions.add(CourseProgressSpecifications.ofEnrollment(enrollmentId));
    dataScope().ifPresent(conditions::add);
    return courseProgressRepository
        .findOne(Specification.allOf(conditions))
        .map(this::toResponse)
        .orElseThrow(CourseProgressService::notFound);
  }

  /** May be repeated: a lesson that is already finished changes nothing. */
  @StudentOnly
  @Transactional
  public CourseProgressResponse completeLesson(UUID enrollmentId, CompleteLessonRequest request) {
    CourseProgress progress =
        courseProgressRepository
            .findForChangeByStudent(enrollmentId, currentUser.id())
            .orElseThrow(CourseProgressService::notFound);
    progress.requireEnrolled();
    UUID lessonId = request.lessonId();
    if (!courseLessonRepository.existsByCourseIdAndLessonId(progress.getCourseId(), lessonId)) {
      throw new BusinessException(ProgressErrorCode.LESSON_NOT_IN_COURSE);
    }
    if (!lessonCompletionRepository.existsByCourseProgressIdAndLessonId(
        progress.getId(), lessonId)) {
      lessonCompletionRepository.saveAndFlush(
          LessonCompletion.create(progress.getId(), lessonId, clock.instant()));
    }
    CourseProgressResponse response = toResponse(progress);
    if (progress.completeIfDone(
        response.completedLessons(), response.totalLessons(), clock.instant())) {
      eventPublisher.completed(progress);
      log.info("Enrollment {} finished every lesson", enrollmentId);
      return toResponse(progress);
    }
    return response;
  }

  private CourseProgressResponse toResponse(CourseProgress progress) {
    List<UUID> completedLessonIds = lessonCompletionRepository.findLessonIds(progress.getId());
    long done = completedLessonIds.size();
    long total = courseLessonRepository.countByCourseId(progress.getCourseId());
    return courseProgressMapper.toResponse(
        progress, done, total, percent(done, total), completedLessonIds);
  }

  /** Rounded down, so that 100 always means finished. */
  private static int percent(long done, long total) {
    return total == 0 ? 0 : Math.toIntExact(done * FULL / total);
  }

  /** Empty for administrators, who see the progress of everybody. */
  private Optional<Specification<CourseProgress>> dataScope() {
    if (currentUser.hasRole(Role.ADMIN)) {
      return Optional.empty();
    }
    return Optional.of(
        currentUser.hasRole(Role.INSTRUCTOR)
            ? CourseProgressSpecifications.ofInstructor(currentUser.id())
            : CourseProgressSpecifications.ofStudent(currentUser.id()));
  }

  private static Map<UUID, Long> toMap(List<LessonCount> counts) {
    return counts.stream().collect(Collectors.toMap(LessonCount::id, LessonCount::lessonCount));
  }

  private static BusinessException notFound() {
    return new BusinessException(ProgressErrorCode.COURSE_PROGRESS_NOT_FOUND);
  }
}
