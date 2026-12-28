package com.learning.course.feature.course.service;

import com.learning.course.common.exception.BusinessException;
import com.learning.course.common.security.CurrentUser;
import com.learning.course.common.security.InstructorOnly;
import com.learning.course.feature.course.dto.ChapterResponse;
import com.learning.course.feature.course.dto.CreateChapterRequest;
import com.learning.course.feature.course.dto.UpdateChapterRequest;
import com.learning.course.feature.course.entity.Chapter;
import com.learning.course.feature.course.entity.Course;
import com.learning.course.feature.course.exception.CourseErrorCode;
import com.learning.course.feature.course.mapper.CourseMapper;
import com.learning.course.feature.course.repository.ChapterRepository;
import com.learning.course.feature.course.repository.CourseRepository;
import com.learning.course.feature.course.repository.LessonRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChapterService {

  private final CourseRepository courseRepository;
  private final ChapterRepository chapterRepository;
  private final LessonRepository lessonRepository;
  private final CourseMapper courseMapper;
  private final CurrentUser currentUser;

  @InstructorOnly
  @Transactional
  public ChapterResponse add(UUID courseId, CreateChapterRequest request) {
    Course course =
        courseRepository
            .findForChange(courseId, currentUser.id())
            .orElseThrow(() -> new BusinessException(CourseErrorCode.COURSE_NOT_FOUND));
    Chapter chapter =
        chapterRepository.save(Chapter.create(course, request.title(), request.sortOrder()));
    return courseMapper.toResponse(chapter, List.of());
  }

  @InstructorOnly
  @Transactional
  public ChapterResponse update(UUID id, UpdateChapterRequest request) {
    Chapter chapter =
        chapterRepository
            .findOwned(id, currentUser.id())
            .orElseThrow(() -> new BusinessException(CourseErrorCode.CHAPTER_NOT_FOUND));
    chapter.requireVersion(request.version());
    chapter.changeDetails(request.title(), request.sortOrder());
    return courseMapper.toResponse(
        chapterRepository.saveAndFlush(chapter),
        lessonRepository.findChapterOutline(id).stream().map(courseMapper::toSummary).toList());
  }

  @InstructorOnly
  @Transactional
  public void delete(UUID id) {
    Course course =
        courseRepository
            .findForChangeByChapterId(id, currentUser.id())
            .orElseThrow(() -> new BusinessException(CourseErrorCode.CHAPTER_NOT_FOUND));
    course.requireOpenStructure();
    if (lessonRepository.existsByChapterId(id)) {
      throw new BusinessException(CourseErrorCode.CHAPTER_NOT_EMPTY);
    }
    chapterRepository.deleteById(id);
  }
}
