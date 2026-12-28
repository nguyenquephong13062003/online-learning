package com.learning.course.feature.course.controller;

import static com.learning.course.support.CourseFixture.CHAPTERS;
import static com.learning.course.support.CourseFixture.LESSONS;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.course.common.security.Role;
import com.learning.course.support.ApiClient;
import com.learning.course.support.ApiClient.User;
import com.learning.course.support.CourseFixture;
import com.learning.course.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class LessonControllerIT {

  private final User instructor = User.random(Role.INSTRUCTOR);

  private final ApiClient api;
  private final CourseFixture fixture;

  LessonControllerIT(@Autowired ApiClient api, @Autowired CourseFixture fixture) {
    this.api = api;
    this.fixture = fixture;
  }

  @Test
  void add_videoOnly_returnsLessonWithoutContent() throws Exception {
    String course = fixture.course(instructor, "Java");
    String chapter = fixture.chapter(instructor, course, 1);

    api.post(
            instructor,
            Map.of("title", "Video", "videoUrl", "https://example.com/v/1", "sortOrder", 1),
            CHAPTERS + "/{id}/lessons",
            chapter)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.courseId").value(course))
        .andExpect(jsonPath("$.data.chapterId").value(chapter))
        .andExpect(jsonPath("$.data.videoUrl").value("https://example.com/v/1"))
        .andExpect(jsonPath("$.data.content").doesNotExist());
  }

  @Test
  void add_withoutContentAndVideo_returnsBadRequest() throws Exception {
    String chapter = fixture.chapter(instructor, fixture.course(instructor, "Java"), 1);

    api.post(
            instructor,
            Map.of("title", "Rỗng", "content", "  ", "sortOrder", 1),
            CHAPTERS + "/{id}/lessons",
            chapter)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("content"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"http://example.com/v", "javascript:alert(1)", "example.com"})
  void add_videoLinkThatIsNotHttps_returnsBadRequest(String videoUrl) throws Exception {
    String chapter = fixture.chapter(instructor, fixture.course(instructor, "Java"), 1);

    api.post(
            instructor,
            Map.of("title", "Video", "videoUrl", videoUrl, "sortOrder", 1),
            CHAPTERS + "/{id}/lessons",
            chapter)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("videoUrl"));
  }

  @Test
  void update_publishedLesson_changesContent() throws Exception {
    String lesson = fixture.published(instructor, "Java").lessonId();
    var change = Map.of("title", "Bài 1", "content", "Đã sửa", "sortOrder", 1, "version", 0);

    api.put(instructor, change, LESSONS + "/{id}", lesson)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.content").value("Đã sửa"))
        .andExpect(jsonPath("$.data.version").value(1));
    api.put(instructor, change, LESSONS + "/{id}", lesson)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("VERSION_CONFLICT"));
  }

  @Test
  void delete_lessonOfDraft_removesIt() throws Exception {
    String chapter = fixture.chapter(instructor, fixture.course(instructor, "Java"), 1);
    String lesson = fixture.lesson(instructor, chapter, 1);

    api.delete(instructor, LESSONS + "/{id}", lesson).andExpect(status().isNoContent());
    api.get(instructor, LESSONS + "/{id}", lesson)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("LESSON_NOT_FOUND"));
  }

  @Test
  void delete_lessonOfPublishedCourse_returnsConflict() throws Exception {
    String lesson = fixture.published(instructor, "Java").lessonId();

    api.delete(instructor, LESSONS + "/{id}", lesson)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("COURSE_STRUCTURE_LOCKED"));
  }

  @Test
  void changes_byAnotherInstructor_returnNotFound() throws Exception {
    User other = User.random(Role.INSTRUCTOR);
    String lesson = fixture.published(instructor, "Java").lessonId();
    var change = Map.of("title", "X", "content", "Y", "sortOrder", 1, "version", 0);

    api.put(other, change, LESSONS + "/{id}", lesson).andExpect(status().isNotFound());
    api.delete(other, LESSONS + "/{id}", lesson).andExpect(status().isNotFound());
  }
}
