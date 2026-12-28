package com.learning.course.feature.course.mapper;

import com.learning.course.feature.course.dto.ChapterResponse;
import com.learning.course.feature.course.dto.CourseResponse;
import com.learning.course.feature.course.dto.CourseSummaryResponse;
import com.learning.course.feature.course.dto.LessonResponse;
import com.learning.course.feature.course.dto.LessonSummaryResponse;
import com.learning.course.feature.course.entity.Chapter;
import com.learning.course.feature.course.entity.Course;
import com.learning.course.feature.course.entity.Lesson;
import com.learning.course.feature.course.repository.LessonOutline;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface CourseMapper {

  CourseSummaryResponse toSummary(Course course, long lessonCount);

  CourseResponse toResponse(Course course, List<ChapterResponse> chapters);

  ChapterResponse toResponse(Chapter chapter, List<LessonSummaryResponse> lessons);

  LessonSummaryResponse toSummary(LessonOutline lesson);

  @Mapping(target = "chapterId", source = "chapter.id")
  @Mapping(target = "courseId", source = "chapter.course.id")
  LessonResponse toResponse(Lesson lesson);
}
