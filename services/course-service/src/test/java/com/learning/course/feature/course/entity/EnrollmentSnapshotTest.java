package com.learning.course.feature.course.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class EnrollmentSnapshotTest {

  @Test
  void changeStatus_olderEventArrivesLate_keepsTheNewerStatus() {
    EnrollmentSnapshot snapshot =
        EnrollmentSnapshot.create(
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), EnrollmentStatus.CANCELLED, 2);

    snapshot.changeStatus(EnrollmentStatus.ACTIVE, 1);
    assertThat(snapshot.getStatus()).isEqualTo(EnrollmentStatus.CANCELLED);

    snapshot.changeStatus(EnrollmentStatus.ACTIVE, 3);
    assertThat(snapshot.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
  }
}
