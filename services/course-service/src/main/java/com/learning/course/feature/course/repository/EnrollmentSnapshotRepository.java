package com.learning.course.feature.course.repository;

import com.learning.course.feature.course.entity.EnrollmentSnapshot;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentSnapshotRepository extends JpaRepository<EnrollmentSnapshot, UUID> {

  Optional<EnrollmentSnapshot> findByEnrollmentId(UUID enrollmentId);
}
