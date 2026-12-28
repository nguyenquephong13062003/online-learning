package com.learning.progress.feature.progress.mapper;

import com.learning.progress.feature.progress.dto.CourseProgressResponse;
import com.learning.progress.feature.progress.dto.CourseProgressSummaryResponse;
import com.learning.progress.feature.progress.entity.CourseProgress;
import java.util.List;
import java.util.UUID;
import org.mapstruct.Mapper;

@Mapper
public interface CourseProgressMapper {

  CourseProgressSummaryResponse toSummary(
      CourseProgress progress, long completedLessons, long totalLessons, int percent);

  CourseProgressResponse toResponse(
      CourseProgress progress,
      long completedLessons,
      long totalLessons,
      int percent,
      List<UUID> completedLessonIds);
}
