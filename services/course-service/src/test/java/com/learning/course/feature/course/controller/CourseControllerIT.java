package com.learning.course.feature.course.controller;

import static com.learning.course.support.CourseFixture.COURSES;
import static com.learning.course.support.CourseFixture.LESSONS;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.course.common.security.Role;
import com.learning.course.support.ApiClient;
import com.learning.course.support.ApiClient.User;
import com.learning.course.support.CourseFixture;
import com.learning.course.support.IntegrationTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class CourseControllerIT {

  private final User instructor = User.random(Role.INSTRUCTOR);
  private final User otherInstructor = User.random(Role.INSTRUCTOR);
  private final User student = User.random(Role.STUDENT);
  private final User admin = User.random(Role.ADMIN);

  private final ApiClient api;
  private final CourseFixture fixture;

  CourseControllerIT(@Autowired ApiClient api, @Autowired CourseFixture fixture) {
    this.api = api;
    this.fixture = fixture;
  }

  @Test
  void create_validRequest_returnsDraftOwnedByCaller() throws Exception {
    api.post(instructor, Map.of("title", "Java căn bản", "description", "Từ đầu"), COURSES)
        .andExpect(status().isCreated())
        .andExpect(header().exists("Location"))
        .andExpect(jsonPath("$.data.status").value("DRAFT"))
        .andExpect(jsonPath("$.data.instructorId").value(instructor.id().toString()))
        .andExpect(jsonPath("$.data.instructorName").value(instructor.name()))
        .andExpect(jsonPath("$.data.chapters", hasSize(0)))
        .andExpect(jsonPath("$.data.publishedAt").doesNotExist());
  }

  @Test
  void create_blankTitle_returnsBadRequest() throws Exception {
    api.post(instructor, Map.of("title", " "), COURSES)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.errors[0].field").value("title"));
  }

  @Test
  void getById_draft_isVisibleOnlyToOwnerAndAdmin() throws Exception {
    String id = fixture.course(instructor, "Bản nháp");

    api.get(instructor, COURSES + "/{id}", id).andExpect(status().isOk());
    api.get(admin, COURSES + "/{id}", id).andExpect(status().isOk());
    for (User outsider : new User[] {otherInstructor, student}) {
      api.get(outsider, COURSES + "/{id}", id)
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.errorCode").value("COURSE_NOT_FOUND"));
    }
  }

  @Test
  void getById_published_showsTableOfContentsWithoutContent() throws Exception {
    String id = fixture.course(instructor, "Mục lục");
    String second = fixture.chapter(instructor, id, 2);
    String first = fixture.chapter(instructor, id, 1);
    String lessonTwo = fixture.lesson(instructor, first, 2);
    String lessonOne = fixture.lesson(instructor, first, 1);
    api.post(instructor, null, COURSES + "/{id}/publish", id).andExpect(status().isOk());

    api.get(student, COURSES + "/{id}", id)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.chapters[0].id").value(first))
        .andExpect(jsonPath("$.data.chapters[0].lessons[0].id").value(lessonOne))
        .andExpect(jsonPath("$.data.chapters[0].lessons[1].id").value(lessonTwo))
        .andExpect(jsonPath("$.data.chapters[0].lessons[0].content").doesNotExist())
        .andExpect(jsonPath("$.data.chapters[1].id").value(second))
        .andExpect(jsonPath("$.data.chapters[1].lessons", hasSize(0)));
  }

  @Test
  void search_byTitle_ignoresAccentsAndHidesDrafts() throws Exception {
    String marker = UUID.randomUUID().toString();
    fixture.published(instructor, "Lập trình " + marker);
    fixture.course(instructor, "Lập trình nháp " + marker);
    String url = COURSES + "?q=lap trinh&instructorId=" + instructor.id();

    api.get(student, url)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data", hasSize(1)))
        .andExpect(jsonPath("$.data[0].title").value("Lập trình " + marker))
        .andExpect(jsonPath("$.data[0].lessonCount").value(1))
        .andExpect(jsonPath("$.meta.totalElements").value(1));
    api.get(otherInstructor, url).andExpect(jsonPath("$.data", hasSize(1)));
    api.get(admin, url).andExpect(jsonPath("$.data", hasSize(2)));
    api.get(instructor, url + "&status=DRAFT&sort=title,desc")
        .andExpect(jsonPath("$.data", hasSize(1)))
        .andExpect(jsonPath("$.data[0].lessonCount").value(0));
  }

  @Test
  void search_unknownSortOrStatus_returnsBadRequest() throws Exception {
    api.get(student, COURSES + "?sort=instructorName")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("sort"));
    api.get(student, COURSES + "?status=OPEN").andExpect(status().isBadRequest());
  }

  @Test
  void update_byOwner_changesTitleAndVersion() throws Exception {
    String id = fixture.course(instructor, "Tên cũ");

    api.put(instructor, Map.of("title", "Tên mới", "version", 0), COURSES + "/{id}", id)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("Tên mới"))
        .andExpect(jsonPath("$.data.version").value(1));
    api.put(instructor, Map.of("title", "Tên khác", "version", 0), COURSES + "/{id}", id)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("VERSION_CONFLICT"));
  }

  @Test
  void changes_byAnotherInstructor_returnNotFound() throws Exception {
    String id = fixture.course(instructor, "Của người khác");

    api.put(otherInstructor, Map.of("title", "X", "version", 0), COURSES + "/{id}", id)
        .andExpect(status().isNotFound());
    api.post(otherInstructor, null, COURSES + "/{id}/publish", id).andExpect(status().isNotFound());
    api.post(otherInstructor, null, COURSES + "/{id}/archive", id).andExpect(status().isNotFound());
    api.post(otherInstructor, Map.of("title", "X", "sortOrder", 1), COURSES + "/{id}/chapters", id)
        .andExpect(status().isNotFound());
  }

  @Test
  void publish_withoutLesson_returnsUnprocessable() throws Exception {
    String id = fixture.course(instructor, "Rỗng");
    fixture.chapter(instructor, id, 1);

    api.post(instructor, null, COURSES + "/{id}/publish", id)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.errorCode").value("COURSE_EMPTY"));
  }

  @Test
  void publish_twice_returnsConflict() throws Exception {
    String id = fixture.published(instructor, "Đã xuất bản").courseId();

    api.post(instructor, null, COURSES + "/{id}/publish", id)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("COURSE_STATUS_CONFLICT"));
  }

  @Test
  void archive_byAdmin_closesTheCourse() throws Exception {
    var course = fixture.published(instructor, "Lưu trữ");

    api.post(admin, null, COURSES + "/{id}/archive", course.courseId())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("ARCHIVED"))
        .andExpect(jsonPath("$.data.archivedAt").isNotEmpty());

    api.post(instructor, null, COURSES + "/{id}/archive", course.courseId())
        .andExpect(status().isConflict());
    api.put(
            instructor,
            Map.of("title", "X", "content", "Y", "sortOrder", 1, "version", 0),
            LESSONS + "/{id}",
            course.lessonId())
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("COURSE_STATUS_CONFLICT"));
    api.get(student, COURSES + "/{id}", course.courseId()).andExpect(status().isNotFound());
  }
}
