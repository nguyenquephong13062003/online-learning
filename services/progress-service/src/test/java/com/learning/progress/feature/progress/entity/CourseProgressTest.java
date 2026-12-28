package com.learning.progress.feature.progress.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CourseProgressTest {

  private static final Instant NOW = Instant.parse("2026-12-28T03:00:00Z");

  private final CourseProgress progress =
      CourseProgress.create(
          UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

  @Test
  void completeIfDone_reachedTwice_reportsOnlyTheFirstTime() {
    assertThat(progress.completeIfDone(1, 2, NOW)).isFalse();
    assertThat(progress.completeIfDone(2, 2, NOW)).isTrue();
    assertThat(progress.completeIfDone(2, 2, NOW.plusSeconds(1))).isFalse();
    assertThat(progress.getCompletedAt()).isEqualTo(NOW);
  }

  @Test
  void changeEnrollmentStatus_olderEventArrivesLate_keepsTheNewerStatus() {
    progress.changeEnrollmentStatus(EnrollmentStatus.COMPLETED, 3);
    progress.changeEnrollmentStatus(EnrollmentStatus.CANCELLED, 2);

    assertThat(progress.getEnrollmentStatus()).isEqualTo(EnrollmentStatus.COMPLETED);
  }
}
