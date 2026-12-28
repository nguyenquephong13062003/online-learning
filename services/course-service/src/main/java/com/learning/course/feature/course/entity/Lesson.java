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

/** Text, a video link, or both. */
@Entity
@Table(name = "lessons")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lesson extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "chapter_id", updatable = false)
  private Chapter chapter;

  @Column(nullable = false, length = 200)
  private String title;

  @Column(columnDefinition = "text")
  private String content;

  @Column(length = 500)
  private String videoUrl;

  @Column(nullable = false)
  private int sortOrder;

  public static Lesson create(
      Chapter chapter, String title, String content, String videoUrl, int sortOrder) {
    chapter.getCourse().requireOpenStructure();
    Lesson lesson = new Lesson();
    lesson.chapter = chapter;
    lesson.title = title;
    lesson.content = blankToNull(content);
    lesson.videoUrl = videoUrl;
    lesson.sortOrder = sortOrder;
    return lesson;
  }

  public void changeDetails(
      String newTitle, String newContent, String newVideoUrl, int newSortOrder) {
    chapter.getCourse().requireEditable();
    title = newTitle;
    content = blankToNull(newContent);
    videoUrl = newVideoUrl;
    sortOrder = newSortOrder;
  }

  private static String blankToNull(String text) {
    return text == null || text.isBlank() ? null : text;
  }
}
