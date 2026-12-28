package com.learning.course.feature.course.service;

import com.learning.course.common.persistence.ProcessedMessages;
import com.learning.course.feature.course.entity.EnrollmentSnapshot;
import com.learning.course.feature.course.messaging.EnrollmentStatusMessage;
import com.learning.course.feature.course.repository.EnrollmentSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Called only by the message consumer, so there is no user whose role could be checked. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentSnapshotService {

  private final EnrollmentSnapshotRepository enrollmentSnapshotRepository;
  private final ProcessedMessages processedMessages;

  @Transactional
  public void apply(EnrollmentStatusMessage message) {
    if (!processedMessages.markIfNew(message.messageId())) {
      log.info("Message {} was already handled", message.messageId());
      return;
    }
    enrollmentSnapshotRepository
        .findByEnrollmentId(message.enrollmentId())
        .ifPresentOrElse(
            snapshot -> snapshot.changeStatus(message.status(), message.statusVersion()),
            () -> enrollmentSnapshotRepository.save(toSnapshot(message)));
    log.info("Enrollment {} is now {}", message.enrollmentId(), message.status());
  }

  private static EnrollmentSnapshot toSnapshot(EnrollmentStatusMessage message) {
    return EnrollmentSnapshot.create(
        message.enrollmentId(),
        message.courseId(),
        message.studentId(),
        message.status(),
        message.statusVersion());
  }
}
