package com.learning.course.feature.course.controller;

import static com.learning.course.support.CourseFixture.CHAPTERS;
import static com.learning.course.support.CourseFixture.COURSES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.course.common.security.Role;
import com.learning.course.support.ApiClient;
import com.learning.course.support.ApiClient.User;
import com.learning.course.support.CourseFixture;
import com.learning.course.support.IntegrationTest;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class ChapterControllerIT {

  private final User instructor = User.random(Role.INSTRUCTOR);

  private final ApiClient api;
  private final CourseFixture fixture;

  ChapterControllerIT(@Autowired ApiClient api, @Autowired CourseFixture fixture) {
    this.api = api;
    this.fixture = fixture;
  }

  @Test
  void add_sortOrderOutOfRange_returnsBadRequest() throws Exception {
    String course = fixture.course(instructor, "Java");

    api.post(
            instructor,
            Map.of("title", "Chương 0", "sortOrder", 0),
            COURSES + "/{id}/chapters",
            course)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("sortOrder"));
  }

  @Test
  void update_publishedCourse_changesTitleAndKeepsLessons() throws Exception {
    var course = fixture.published(instructor, "Java");

    api.put(
            instructor,
            Map.of("title", "Tên mới", "sortOrder", 5, "version", 0),
            CHAPTERS + "/{id}",
            course.chapterId())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("Tên mới"))
        .andExpect(jsonPath("$.data.sortOrder").value(5))
        .andExpect(jsonPath("$.data.version").value(1))
        .andExpect(jsonPath("$.data.lessons", hasSize(1)));
  }

  @Test
  void delete_emptyChapterOfDraft_removesIt() throws Exception {
    String course = fixture.course(instructor, "Java");
    String chapter = fixture.chapter(instructor, course, 1);

    api.delete(instructor, CHAPTERS + "/{id}", chapter).andExpect(status().isNoContent());
    api.delete(instructor, CHAPTERS + "/{id}", chapter)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("CHAPTER_NOT_FOUND"));
  }

  @Test
  void delete_chapterWithLesson_returnsConflict() throws Exception {
    String chapter = fixture.chapter(instructor, fixture.course(instructor, "Java"), 1);
    fixture.lesson(instructor, chapter, 1);

    api.delete(instructor, CHAPTERS + "/{id}", chapter)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("CHAPTER_NOT_EMPTY"));
  }

  @Test
  void structureChanges_afterPublishing_returnConflict() throws Exception {
    var course = fixture.published(instructor, "Java");
    var lesson = Map.of("title", "Bài mới", "content", "x", "sortOrder", 2);

    api.post(
            instructor,
            Map.of("title", "Chương mới", "sortOrder", 2),
            COURSES + "/{id}/chapters",
            course.courseId())
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("COURSE_STRUCTURE_LOCKED"));
    api.post(instructor, lesson, CHAPTERS + "/{id}/lessons", course.chapterId())
        .andExpect(status().isConflict());
    api.delete(instructor, CHAPTERS + "/{id}", course.chapterId())
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("COURSE_STRUCTURE_LOCKED"));
  }

  @Test
  void changes_byAnotherInstructor_returnNotFound() throws Exception {
    User other = User.random(Role.INSTRUCTOR);
    String chapter = fixture.chapter(instructor, fixture.course(instructor, "Java"), 1);

    api.put(other, Map.of("title", "X", "sortOrder", 1, "version", 0), CHAPTERS + "/{id}", chapter)
        .andExpect(status().isNotFound());
    api.delete(other, CHAPTERS + "/{id}", chapter).andExpect(status().isNotFound());
    api.post(
            other,
            Map.of("title", "X", "content", "Y", "sortOrder", 1),
            CHAPTERS + "/{id}/lessons",
            chapter)
        .andExpect(status().isNotFound());
  }

  @RepeatedTest(5)
  void addLesson_whilePublishing_isInTheEventOrRejected() throws Exception {
    String course = fixture.course(instructor, "Java");
    String chapter = fixture.chapter(instructor, course, 1);
    fixture.lesson(instructor, chapter, 1);

    try (var executor = Executors.newFixedThreadPool(2)) {
      var add = CompletableFuture.supplyAsync(() -> addSecondLesson(chapter), executor);
      var publish =
          CompletableFuture.supplyAsync(
              () -> {
                try {
                  return api.read(
                      api.post(instructor, null, COURSES + "/{id}/publish", course),
                      "/data/chapters/0/lessons/1/id");
                } catch (Exception ex) {
                  throw new IllegalStateException(ex);
                }
              },
              executor);
      boolean added = add.join() == 201;
      boolean published = !publish.join().isEmpty();

      assertThat(published).isEqualTo(added);
    }
  }

  private int addSecondLesson(String chapter) {
    try {
      return api.post(
              instructor,
              Map.of("title", "Bài 2", "content", "x", "sortOrder", 2),
              CHAPTERS + "/{id}/lessons",
              chapter)
          .andReturn()
          .getResponse()
          .getStatus();
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }
}
