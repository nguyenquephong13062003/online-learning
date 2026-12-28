package com.learning.course.feature.course.service;

import com.learning.course.common.exception.BusinessException;
import com.learning.course.common.persistence.PageQuery;
import com.learning.course.common.security.AnyRole;
import com.learning.course.common.security.AnyUser;
import com.learning.course.common.security.CurrentUser;
import com.learning.course.common.security.InstructorOnly;
import com.learning.course.common.security.Role;
import com.learning.course.common.security.StaffOnly;
import com.learning.course.feature.course.dto.ChapterResponse;
import com.learning.course.feature.course.dto.CourseResponse;
import com.learning.course.feature.course.dto.CourseSearchRequest;
import com.learning.course.feature.course.dto.CourseSummaryResponse;
import com.learning.course.feature.course.dto.CreateCourseRequest;
import com.learning.course.feature.course.dto.UpdateCourseRequest;
import com.learning.course.feature.course.entity.Course;
import com.learning.course.feature.course.entity.CourseStatus;
import com.learning.course.feature.course.exception.CourseErrorCode;
import com.learning.course.feature.course.mapper.CourseMapper;
import com.learning.course.feature.course.messaging.CourseEventPublisher;
import com.learning.course.feature.course.repository.ChapterRepository;
import com.learning.course.feature.course.repository.CourseRepository;
import com.learning.course.feature.course.repository.CourseSpecifications;
import com.learning.course.feature.course.repository.LessonCount;
import com.learning.course.feature.course.repository.LessonOutline;
import com.learning.course.feature.course.repository.LessonRepository;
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

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

  private static final Set<String> SORTABLE = Set.of("publishedAt", "title");

  private final CourseRepository courseRepository;
  private final ChapterRepository chapterRepository;
  private final LessonRepository lessonRepository;
  private final CourseMapper courseMapper;
  private final CourseEventPublisher eventPublisher;
  private final CurrentUser currentUser;
  private final Clock clock;

  @AnyUser
  public Page<CourseSummaryResponse> search(CourseSearchRequest request, PageQuery page) {
    Page<Course> courses =
        courseRepository.findAll(
            Specification.allOf(filters(request)),
            page.toPageable(SORTABLE, Sort.by("publishedAt").descending()));
    Map<UUID, Long> lessonCounts =
        lessonRepository.countByCourseIds(courses.map(Course::getId).getContent()).stream()
            .collect(Collectors.toMap(LessonCount::courseId, LessonCount::lessonCount));
    return courses.map(
        course -> courseMapper.toSummary(course, lessonCounts.getOrDefault(course.getId(), 0L)));
  }

  @AnyRole
  public CourseResponse getById(UUID id) {
    List<Specification<Course>> conditions = new ArrayList<>();
    conditions.add(CourseSpecifications.hasId(id));
    visibility().ifPresent(conditions::add);
    return courseRepository
        .findOne(Specification.allOf(conditions))
        .map(this::toResponse)
        .orElseThrow(CourseService::notFound);
  }

  @InstructorOnly
  @Transactional
  public CourseResponse create(CreateCourseRequest request) {
    Course course =
        courseRepository.save(
            Course.create(
                currentUser.id(),
                currentUser.displayName(),
                request.title(),
                request.description()));
    log.info("Course {} created", course.getId());
    return courseMapper.toResponse(course, List.of());
  }

  @InstructorOnly
  @Transactional
  public CourseResponse update(UUID id, UpdateCourseRequest request) {
    Course course =
        courseRepository
            .findByIdAndInstructorId(id, currentUser.id())
            .orElseThrow(CourseService::notFound);
    course.requireVersion(request.version());
    course.changeDetails(request.title(), request.description());
    return toResponse(courseRepository.saveAndFlush(course));
  }

  @InstructorOnly
  @Transactional
  public CourseResponse publish(UUID id) {
    Course course =
        courseRepository.findForChange(id, currentUser.id()).orElseThrow(CourseService::notFound);
    List<UUID> lessonIds = lessonRepository.findIdsByCourseId(id);
    course.publish(lessonIds.size(), clock.instant());
    courseRepository.flush();
    eventPublisher.published(course, lessonIds);
    log.info("Course {} published with {} lessons", id, lessonIds.size());
    return toResponse(course);
  }

  @StaffOnly
  @Transactional
  public CourseResponse archive(UUID id) {
    Optional<Course> found =
        currentUser.hasRole(Role.ADMIN)
            ? courseRepository.findById(id)
            : courseRepository.findByIdAndInstructorId(id, currentUser.id());
    Course course = found.orElseThrow(CourseService::notFound);
    course.archive(clock.instant());
    log.info("Course {} archived", id);
    return toResponse(courseRepository.saveAndFlush(course));
  }

  private List<Specification<Course>> filters(CourseSearchRequest request) {
    List<Specification<Course>> filters = new ArrayList<>();
    visibility().ifPresent(filters::add);
    if (request.q() != null && !request.q().isBlank()) {
      filters.add(CourseSpecifications.titleContains(request.q()));
    }
    if (request.instructorId() != null) {
      filters.add(CourseSpecifications.taughtBy(request.instructorId()));
    }
    if (request.status() != null) {
      filters.add(CourseSpecifications.hasStatus(request.status()));
    }
    return filters;
  }

  /** Empty for callers who see every course. */
  private Optional<Specification<Course>> visibility() {
    Specification<Course> published = CourseSpecifications.hasStatus(CourseStatus.PUBLISHED);
    if (currentUser.hasRole(Role.ADMIN) || currentUser.hasRole(Role.SERVICE)) {
      return Optional.empty();
    }
    if (currentUser.hasRole(Role.INSTRUCTOR)) {
      return Optional.of(published.or(CourseSpecifications.taughtBy(currentUser.id())));
    }
    return Optional.of(published.or(CourseSpecifications.archivedButStudiedBy(currentUser.id())));
  }

  private CourseResponse toResponse(Course course) {
    Map<UUID, List<LessonOutline>> lessonsByChapter =
        lessonRepository.findOutline(course.getId()).stream()
            .collect(Collectors.groupingBy(LessonOutline::chapterId));
    List<ChapterResponse> chapters =
        chapterRepository.findByCourseIdOrderBySortOrderAscCreatedAtAsc(course.getId()).stream()
            .map(chapter ->
                courseMapper.toResponse(
                    chapter,
                    lessonsByChapter.getOrDefault(chapter.getId(), List.of()).stream()
                        .map(courseMapper::toSummary)
                        .toList()))
            .toList();
    return courseMapper.toResponse(course, chapters);
  }

  private static BusinessException notFound() {
    return new BusinessException(CourseErrorCode.COURSE_NOT_FOUND);
  }
}
