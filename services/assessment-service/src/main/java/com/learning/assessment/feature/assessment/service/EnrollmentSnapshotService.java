package com.learning.assessment.feature.assessment.service;

import com.learning.assessment.common.persistence.ProcessedMessages;
import com.learning.assessment.feature.assessment.entity.EnrollmentSnapshot;
import com.learning.assessment.feature.assessment.messaging.EnrollmentStatusMessage;
import com.learning.assessment.feature.assessment.repository.EnrollmentSnapshotRepository;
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
    EnrollmentSnapshot snapshot =
        enrollmentSnapshotRepository
            .findByEnrollmentId(message.enrollmentId())
            .orElseGet(() ->
                EnrollmentSnapshot.create(
                    message.enrollmentId(), message.courseId(), message.studentId()));
    snapshot.change(
        message.status(), message.statusVersion(), message.courseTitle(), message.studentName());
    enrollmentSnapshotRepository.save(snapshot);
    log.info("Enrollment {} is now {}", message.enrollmentId(), message.status());
  }
}
