# Báo cáo test

Chạy `./gradlew check` ở từng module ngày 28/12/2026, JDK 25. `check` gồm định dạng (Spotless), unit test, integration test với PostgreSQL và Kafka thật (Testcontainers), test đối chiếu với OpenAPI, luật kiến trúc (ArchUnit) và mức phủ tối thiểu 80% cho các lớp service (JaCoCo).

| Module | Số test | Thất bại | Phủ dòng, toàn module |
|---|---:|---:|---:|
| gateway | 14 | 0 | 93% |
| user-service | 43 | 0 | 91% |
| course-service | 76 | 0 | 94% |
| enrollment-service | 51 | 0 | 93% |
| progress-service | 36 | 0 | 92% |
| assessment-service | 79 | 0 | 95% |
| notification-service | 28 | 0 | 88% |
| **Tổng** | **327** | **0** | |

Kiểm tra trên hệ thống đang chạy bằng Docker Compose, cùng ngày:

| Kiểm tra | Kết quả |
|---|---|
| `deploy/scripts/smoke-test.sh` | 9/9 đạt |
| `deploy/scripts/demo-flow.sh` | Đạt cả luồng |
| Postman, thư mục *Luồng chính*, chạy bằng Newman 6.2.3 | 33 yêu cầu, 47/47 kiểm tra đạt |
| Quy tắc cảnh báo, `promtool test rules` | Đạt |

Các test quan trọng cho rủi ro của đề tài:

| Rủi ro | Test |
|---|---|
| Ghi danh trùng, cùng lúc | `EnrollmentConcurrencyIT` |
| Ghi nhận tiến độ lặp, hai bài cuối cùng lúc | `LessonCompletionConcurrencyIT` |
| Nộp bài trùng, vượt số lượt | `AttemptConcurrencyIT` |
| Nhận trùng sự kiện | `EnrollmentCompletionIT`, `LearningEventConsumerIT`, `AssessmentMessagingIT` |
| Xem hoặc sửa dữ liệu của người khác | Test 403, 404 trong các `*ControllerIT`, `LessonAccessIT` |
