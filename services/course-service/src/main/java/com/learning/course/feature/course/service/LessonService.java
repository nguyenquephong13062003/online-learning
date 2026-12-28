package com.learning.course.feature.course.service;

import com.learning.course.common.exception.BusinessException;
import com.learning.course.common.security.AnyUser;
import com.learning.course.common.security.CurrentUser;
import com.learning.course.common.security.InstructorOnly;
import com.learning.course.common.security.Role;
import com.learning.course.feature.course.dto.CreateLessonRequest;
import com.learning.course.feature.course.dto.LessonResponse;
import com.learning.course.feature.course.dto.UpdateLessonRequest;
import com.learning.course.feature.course.entity.Chapter;
import com.learning.course.feature.course.entity.Lesson;
import com.learning.course.feature.course.exception.CourseErrorCode;
import com.learning.course.feature.course.mapper.CourseMapper;
import com.learning.course.feature.course.repository.ChapterRepository;
import com.learning.course.feature.course.repository.CourseRepository;
import com.learning.course.feature.course.repository.LessonRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LessonService {

  private final CourseRepository courseRepository;
  private final ChapterRepository chapterRepository;
  private final LessonRepository lessonRepository;
  private final CourseMapper courseMapper;
  private final CurrentUser currentUser;

  /** The content is for administrators, the course's instructor and its students only. */
  @AnyUser
  public LessonResponse getById(UUID id) {
    Optional<Lesson> lesson;
    if (currentUser.hasRole(Role.ADMIN)) {
      lesson = lessonRepository.findWithCourse(id);
    } else if (currentUser.hasRole(Role.INSTRUCTOR)) {
      lesson = lessonRepository.findOwned(id, currentUser.id());
    } else {
      lesson = lessonRepository.findForStudent(id, currentUser.id());
    }
    return lesson.map(courseMapper::toResponse).orElseThrow(LessonService::notFound);
  }

  @InstructorOnly
  @Transactional
  public LessonResponse add(UUID chapterId, CreateLessonRequest request) {
    // Locks the course first; the chapter could be deleted while this request waits.
    Chapter chapter =
        courseRepository
            .findForChangeByChapterId(chapterId, currentUser.id())
            .flatMap(course -> chapterRepository.findById(chapterId))
            .orElseThrow(() -> new BusinessException(CourseErrorCode.CHAPTER_NOT_FOUND));
    Lesson lesson =
        Lesson.create(
            chapter, request.title(), request.content(), request.videoUrl(), request.sortOrder());
    return courseMapper.toResponse(lessonRepository.save(lesson));
  }

  @InstructorOnly
  @Transactional
  public LessonResponse update(UUID id, UpdateLessonRequest request) {
    Lesson lesson =
        lessonRepository.findOwned(id, currentUser.id()).orElseThrow(LessonService::notFound);
    lesson.requireVersion(request.version());
    lesson.changeDetails(
        request.title(), request.content(), request.videoUrl(), request.sortOrder());
    return courseMapper.toResponse(lessonRepository.saveAndFlush(lesson));
  }

  @InstructorOnly
  @Transactional
  public void delete(UUID id) {
    courseRepository
        .findForChangeByLessonId(id, currentUser.id())
        .orElseThrow(LessonService::notFound)
        .requireOpenStructure();
    lessonRepository.deleteById(id);
  }

  private static BusinessException notFound() {
    return new BusinessException(CourseErrorCode.LESSON_NOT_FOUND);
  }
}
