# Kế hoạch, 28/12/2026 (đã duyệt 28/12/2026)

Loại dự án: LARGE. Package gốc: `com.learning`. Java 25, Spring Boot 4.2.x, Spring Cloud 2026.0.x. Đầu vào: PASS, chủ dự án đã xác nhận AS-1 đến AS-7 trong `business-requirements.md`.

Theo mục 1.2 của AGENTS.md, kế hoạch đã duyệt gồm cả schema trong `er-model.md`, API và sự kiện trong `contracts/`, và dependency dưới đây.

## Cấu trúc: monorepo

```text
online-learning/
├── AGENTS.md, ER-AGENT.md, API-AGENT.md, CLAUDE.md
├── gateway/                    Spring Cloud Gateway: định tuyến, giới hạn tần suất, kiểm tra token
├── services/{user,course,enrollment,progress,assessment,notification}-service/
├── contracts/                  OpenAPI và schema sự kiện
├── deploy/                     Keycloak realm, Prometheus, Grafana, Fluent Bit, script deploy và rollback
├── docs/
├── postman/
├── compose.yaml                hạ tầng và ứng dụng
├── compose.monitoring.yaml     Prometheus, Alertmanager, Grafana
├── compose.logging.yaml        Fluent Bit, Elasticsearch, Kibana
└── .github/workflows/
```

Chọn monorepo vì một người phát triển và các hợp đồng thay đổi cùng nhau. Mỗi service vẫn có Gradle Wrapper, build, image và database riêng.

## Service, entity và feature

| Service | Feature | Entity | Phụ thuộc |
|---|---|---|---|
| user-service | user | users | Keycloak (HTTP) |
| course-service | course | courses, chapters, lessons, enrollment_snapshots | Sự kiện ghi danh |
| enrollment-service | enrollment | enrollments | course-service (HTTP); sự kiện học hết bài, chấm bài |
| progress-service | progress | course_progress, lesson_completions, course_lessons | Sự kiện xuất bản khóa, ghi danh |
| assessment-service | assessment | assessments, questions, question_options, attempts, attempt_answers, enrollment_snapshots | course-service (HTTP); sự kiện ghi danh |
| notification-service | notification | notifications | Sự kiện ghi danh, chấm bài |

## Thứ tự làm

Bước 1 là bộ tài liệu này.

| Bước | Nội dung | Xong khi |
|---|---|---|
| 2 | Khung repository, file quy tắc, `.gitattributes`, quyền chạy của script, workflow CI | Pull request đầu tiên chạy CI xanh |
| 3 | course-service đầy đủ làm mẫu, rồi user-service | `./gradlew check` pass |
| 4 | enrollment-service, progress-service: outbox, sự kiện, idempotent | check pass; test ghi danh trùng, hai bài cuối cùng lúc, nhận trùng sự kiện |
| 5 | assessment-service, notification-service | check pass; test nộp trùng, vượt số lượt, không lộ đáp án |
| 6 | Gateway, Keycloak, Compose | Luồng từ tạo khóa tới hoàn thành khóa chạy thật qua gateway trên Linux |
| 7 | Monitoring, cảnh báo, log EFK với Correlation ID | Dashboard có số liệu thật; truy được một request trên Kibana |
| 8 | GHCR, deploy, smoke test, rollback | Deploy và rollback thật trên server; chưa có server thì chạy thử trên máy Linux cục bộ và ghi rõ |
| 9 | README, sơ đồ, Postman, ADR, minh chứng, kịch bản demo | Clone về làm theo được |

Mỗi bước là một hoặc vài pull request.

## Dependency

- Service: webmvc, validation, data-jpa, flyway, security-oauth2-resource-server, actuator, opentelemetry, micrometer-registry-prometheus, springdoc-openapi, MapStruct, Lombok, driver PostgreSQL.
- Chỉ nơi cần: kafka (mọi service trừ user); security-oauth2-client và circuitbreaker-resilience4j (user, enrollment, assessment). Gọi Keycloak Admin API bằng `RestClient`, không thêm thư viện riêng.
- Gateway: spring-cloud-starter-gateway, circuitbreaker-resilience4j, Redis cho giới hạn tần suất.
- Test và chất lượng: JUnit, Mockito, AssertJ, Awaitility, Testcontainers, ArchUnit, Spotless, JaCoCo.
- Hạ tầng: PostgreSQL 18, Kafka, Keycloak, Redis, Prometheus, Alertmanager, Grafana, Fluent Bit, Elasticsearch, Kibana.

Phiên bản lấy theo dự án library-management, vì bộ này đã chạy CI đạt. Kiểm tra lại bản vá mới nhất khi bắt đầu bước 2.

## Bảng truy vết

| Yêu cầu | Entity | Service | Endpoint / job | Role | Migration | Test |
|---|---|---|---|---|---|---|
| BR-001 đến BR-004 Tài khoản | users | user | API-001 đến 006; đăng ký ở Keycloak | ADMIN; hồ sơ của mình: tất cả | create_users_table | UserControllerIT |
| BR-005, 006, 008 Khóa học | courses | course | API-007 đến 012; topic course.published | INSTRUCTOR; lưu trữ thêm ADMIN; xem: tất cả | create_course_tables | CourseControllerIT |
| BR-005, 009, 010 Chương, bài học | chapters, lessons | course | API-013 đến 019 | INSTRUCTOR; xem bài: ADMIN, INSTRUCTOR, STUDENT của khóa | create_course_tables | ChapterControllerIT, LessonControllerIT |
| BR-007 Chỉ quản lý khóa của mình | instructor_id | course, enrollment, progress, assessment | Mọi endpoint của INSTRUCTOR | INSTRUCTOR | theo từng service | Test giảng viên khác nhận 404 ở mỗi service |
| BR-011 đến 015 Ghi danh, hủy | enrollments | enrollment | API-020 đến 023; topic status-changed | STUDENT; xem: tất cả theo phạm vi | create_enrollment_tables | EnrollmentControllerIT, EnrollmentConcurrencyIT |
| BR-016 Quyền xem bài và đề | enrollment_snapshots | course, assessment | API-017, 028, 029; topic status-changed | STUDENT của khóa | theo từng service | LessonAccessIT, AssessmentControllerIT |
| BR-017 đến 019 Tiến độ | course_progress, lesson_completions, course_lessons | progress | API-024 đến 026; topic course-progress.completed | STUDENT; xem: tất cả theo phạm vi | create_progress_tables | CourseProgressControllerIT, LessonCompletionConcurrencyIT |
| BR-020, 021, 023 Bài kiểm tra | assessments, questions, question_options | assessment | API-027 đến 034 | INSTRUCTOR; xem: tất cả theo phạm vi | create_assessment_tables | AssessmentControllerIT, QuestionControllerIT |
| BR-022, 024, 025 Làm bài, chấm điểm | attempts, attempt_answers | assessment | API-035 đến 037; topic attempt.graded | STUDENT; xem: tất cả theo phạm vi | create_assessment_tables | AttemptControllerIT, AttemptConcurrencyIT |
| BR-026 Hoàn thành khóa | enrollments | enrollment | Topic course-progress.completed, attempt.graded | - | create_enrollment_tables | EnrollmentCompletionIT |
| BR-027, 028 Thông báo | notifications | notification | API-038, 039; topic status-changed, attempt.graded | STUDENT | create_notification_tables | NotificationControllerIT, LearningEventConsumerIT |
| BR-002 Vai trò | users.role | tất cả | Keycloak realm | tất cả | - | Test 401, 403 ở mỗi endpoint |
| BR-029 Idempotent | attempts, processed_messages | tất cả trừ user | API-020, 026, 035, mọi topic | - | theo từng service | Test gửi lặp và nhận trùng ở từng service |
| BR-030 Database riêng, message broker | outbox_events, processed_messages | tất cả trừ user | Job gửi outbox | - | theo từng service | OutboxPublisherIT |

## Cần từ chủ dự án

- Bước 2: repository GitHub cho dự án.
- Bước 8: Linux server có Docker và khoảng 8 GB RAM trống. Địa chỉ và khóa SSH lưu trong GitHub Secrets, không gửi vào đây.
