package com.learning.course.support;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.course.support.ApiClient.User;
import java.util.Map;

/** Creates courses through the API, the way an instructor does. */
public class CourseFixture {

  public static final String COURSES = "/api/v1/courses";
  public static final String CHAPTERS = "/api/v1/chapters";
  public static final String LESSONS = "/api/v1/lessons";

  private final ApiClient api;

  public CourseFixture(ApiClient api) {
    this.api = api;
  }

  public String course(User instructor, String title) throws Exception {
    return api.read(
        api.post(instructor, Map.of("title", title), COURSES).andExpect(status().isCreated()),
        "/data/id");
  }

  public String chapter(User instructor, String courseId, int sortOrder) throws Exception {
    return api.read(
        api.post(
                instructor,
                Map.of("title", "Chương " + sortOrder, "sortOrder", sortOrder),
                COURSES + "/{id}/chapters",
                courseId)
            .andExpect(status().isCreated()),
        "/data/id");
  }

  public String lesson(User instructor, String chapterId, int sortOrder) throws Exception {
    return api.read(
        api.post(
                instructor,
                Map.of("title", "Bài " + sortOrder, "content", "Nội dung", "sortOrder", sortOrder),
                CHAPTERS + "/{id}/lessons",
                chapterId)
            .andExpect(status().isCreated()),
        "/data/id");
  }

  /** A published course with one chapter and one lesson. */
  public Published published(User instructor, String title) throws Exception {
    String courseId = course(instructor, title);
    String chapterId = chapter(instructor, courseId, 1);
    String lessonId = lesson(instructor, chapterId, 1);
    api.post(instructor, null, COURSES + "/{id}/publish", courseId).andExpect(status().isOk());
    return new Published(courseId, chapterId, lessonId);
  }

  public record Published(String courseId, String chapterId, String lessonId) {}
}
