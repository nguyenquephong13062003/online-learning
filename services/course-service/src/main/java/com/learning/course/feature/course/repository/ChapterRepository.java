package com.learning.course.feature.course.repository;

import com.learning.course.feature.course.entity.Chapter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ChapterRepository extends JpaRepository<Chapter, UUID> {

  List<Chapter> findByCourseIdOrderBySortOrderAscCreatedAtAsc(UUID courseId);

  @Query(
      """
      select ch from Chapter ch join fetch ch.course c
      where ch.id = :id and c.instructorId = :instructorId
      """)
  Optional<Chapter> findOwned(UUID id, UUID instructorId);
}
