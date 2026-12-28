package com.learning.progress.feature.progress.service;

import com.learning.progress.common.persistence.ProcessedMessages;
import com.learning.progress.feature.progress.entity.CourseLesson;
import com.learning.progress.feature.progress.entity.CourseProgress;
import com.learning.progress.feature.progress.messaging.CoursePublishedMessage;
import com.learning.progress.feature.progress.messaging.EnrollmentStatusMessage;
import com.learning.progress.feature.progress.repository.CourseLessonRepository;
import com.learning.progress.feature.progress.repository.CourseProgressRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prepares what progress is measured on, from the events of the other services.
 *
 * <p>Called only by the message consumer, so there is no user whose role could be checked.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProgressSetupService {

  private final CourseLessonRepository courseLessonRepository;
  private final CourseProgressRepository courseProgressRepository;
  private final ProcessedMessages processedMessages;

  @Transactional
  public void saveLessons(CoursePublishedMessage message) {
    if (isRepeated(message.messageId())) {
      return;
    }
    courseLessonRepository.saveAll(
        message.lessonIds().stream()
            .map(lessonId -> CourseLesson.create(message.courseId(), lessonId))
            .toList());
    log.info("Course {} has {} lessons", message.courseId(), message.lessonIds().size());
  }

  @Transactional
  public void applyEnrollment(EnrollmentStatusMessage message) {
    if (isRepeated(message.messageId())) {
      return;
    }
    CourseProgress progress =
        courseProgressRepository
            .findForChange(message.enrollmentId())
            .orElseGet(() ->
                CourseProgress.create(
                    message.enrollmentId(),
                    message.courseId(),
                    message.studentId(),
                    message.instructorId()));
    progress.changeEnrollmentStatus(message.status(), message.statusVersion());
    courseProgressRepository.save(progress);
    log.info("Enrollment {} is now {}", message.enrollmentId(), message.status());
  }

  private boolean isRepeated(UUID messageId) {
    if (processedMessages.markIfNew(messageId)) {
      return false;
    }
    log.info("Message {} was already handled", messageId);
    return true;
  }
}
