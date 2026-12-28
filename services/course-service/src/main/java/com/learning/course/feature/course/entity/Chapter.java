package com.learning.course.feature.course.entity;

import com.learning.course.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "chapters")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Chapter extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "course_id", updatable = false)
  private Course course;

  @Column(nullable = false, length = 200)
  private String title;

  @Column(nullable = false)
  private int sortOrder;

  public static Chapter create(Course course, String title, int sortOrder) {
    course.requireOpenStructure();
    Chapter chapter = new Chapter();
    chapter.course = course;
    chapter.title = title;
    chapter.sortOrder = sortOrder;
    return chapter;
  }

  public void changeDetails(String newTitle, int newSortOrder) {
    course.requireEditable();
    title = newTitle;
    sortOrder = newSortOrder;
  }
}
