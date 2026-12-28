# Yêu cầu API

Phiên bản 1.0.0, 28/12/2026, theo ER v1.0.0. Nhóm A đến O và quy tắc quyền dựa trên 12 quy tắc đã duyệt; danh mục endpoint, đặc tả hành động và các giả định AS đã duyệt cùng `plan.md`. Hợp đồng: `contracts/{service}/openapi.yaml`.

| Nhóm | Quyết định | Nội dung | BR |
|---|---|---|---|
| A. CRUD | YES | Khóa học, chương, bài học, bài kiểm tra, câu hỏi. Ghi danh, tiến độ, lượt làm bài và thông báo chỉ tạo qua hành động | BR-005, BR-020 |
| B. Phân quyền | YES | ADMIN, INSTRUCTOR, STUDENT | BR-002, BR-007, BR-016 |
| C. Tìm kiếm, lọc | YES | Khóa theo tên, giảng viên, trạng thái; ghi danh, tiến độ, lượt làm theo khóa và học viên | BR-005, BR-015 |
| D. Hành động | YES | Xuất bản, lưu trữ, ghi danh, hủy, hoàn thành bài, mở bài kiểm tra, nộp bài, khóa và mở tài khoản | BR-004, BR-008, BR-011, BR-013, BR-018, BR-024 |
| E. Dashboard nghiệp vụ | NO | Đề tài chỉ yêu cầu dashboard Grafana | |
| F. Report | NO | Đề tài không nêu | |
| G. Thông báo | YES | Trong ứng dụng, cho học viên | BR-027, BR-028 |
| H. Job | YES | Chỉ có job kỹ thuật gửi outbox lên Kafka | BR-030 |
| I. File, import | NO | Bài học chỉ có văn bản và link | BR-010 |
| J. Audit | NO | Đề tài không nêu | |
| K. Tích hợp ngoài | NO | Chỉ có Keycloak cho đăng nhập và tài khoản | |
| L. Realtime | NO | Đề tài không nêu | |
| M. Multi-tenant | NO | Một nền tảng | |
| N. Yêu cầu tải | NO | Đề tài để load test ở phần mở rộng | |
| O. Xuất theo template | NO | Đề tài không nêu | |

## Ma trận quyền

`OWN` của INSTRUCTOR là thuộc khóa do mình tạo. `OWN` của STUDENT là của chính mình; với bài học và bài kiểm tra là thuộc khóa mình đang học hoặc đã hoàn thành.

| Entity / hành động | ADMIN | INSTRUCTOR | STUDENT |
|---|---|---|---|
| users: xem hồ sơ của mình | OWN | OWN | OWN |
| users: tìm, xem, tạo giảng viên, khóa, mở | ALL | - | - |
| courses: tìm, xem kèm mục lục (1) | ALL | ALL | ALL |
| courses: tạo, sửa, xuất bản | - | OWN | - |
| courses: lưu trữ | ALL | OWN | - |
| chapters, lessons: thêm, sửa, xóa | - | OWN | - |
| lessons: xem nội dung | ALL | OWN | OWN |
| enrollments: ghi danh, hủy | - | - | OWN |
| enrollments: xem | ALL | OWN | OWN |
| course_progress: xem | ALL | OWN | OWN |
| course_progress: đánh dấu hoàn thành bài | - | - | OWN |
| assessments, questions: tạo, sửa, xóa câu hỏi, mở bài | - | OWN | - |
| assessments: xem (2) | ALL | OWN | OWN |
| attempts: nộp bài | - | - | OWN |
| attempts: xem (2) | ALL | OWN | OWN |
| notifications: xem, đánh dấu đã đọc | - | - | OWN |

1. Áp dụng cho khóa đã xuất bản. Khóa nháp chỉ giảng viên của khóa và ADMIN thấy. Khóa lưu trữ thêm học viên của khóa thấy. Ngoài các trường hợp này trả 404.
2. STUDENT chỉ thấy bài đã mở. Đáp án đúng chỉ trả cho ADMIN và giảng viên của khóa.

Bổ sung **SERVICE**, gọi nội bộ bằng Client Credentials: chỉ được xem khóa học (API-008) ở phạm vi ALL. Mọi hàng khác là `-`.

## Client

| Client | Ai dùng | Cập nhật được ngay không | Ghi chú |
|---|---|---|---|
| Postman, script demo | Người làm đề tài | Có | Đề tài không yêu cầu giao diện web |
| enrollment-service, assessment-service | SERVICE | Có, cùng monorepo | |

## Use case

| Mã | Use case | Vai trò |
|---|---|---|
| UC-01 | Đăng ký, đăng nhập và xem hồ sơ của mình | Tất cả |
| UC-02 | Quản lý tài khoản; theo dõi khóa học, ghi danh và kết quả | ADMIN |
| UC-03 | Soạn, xuất bản khóa học và theo dõi học viên của mình | INSTRUCTOR |
| UC-04 | Tìm khóa học và ghi danh | STUDENT |
| UC-05 | Học bài, đánh dấu hoàn thành, xem tiến độ, hủy ghi danh | STUDENT |
| UC-06 | Soạn, mở bài kiểm tra và xem kết quả của học viên | INSTRUCTOR |
| UC-07 | Làm bài kiểm tra và xem kết quả của mình | STUDENT |
| UC-08 | Đọc thông báo | STUDENT |

Đăng ký học viên (BR-003) và đăng nhập dùng trang của Keycloak, nên không có endpoint riêng.

## Danh mục endpoint

| Mã | Endpoint | Việc | UC, BR | Quyền | Service | Biến động |
|---|---|---|---|---|---|---|
| API-001 | GET /api/v1/users/me | Xem hồ sơ của mình | UC-01; BR-001, BR-003 | ADMIN OWN, INSTRUCTOR OWN, STUDENT OWN | user-service | Thấp |
| API-002 | GET /api/v1/users | Tìm tài khoản | UC-02; BR-001, BR-004 | ADMIN ALL | user-service | Thấp |
| API-003 | GET /api/v1/users/{userId} | Xem tài khoản | UC-02; BR-001, BR-004 | ADMIN ALL | user-service | Thấp |
| API-004 | POST /api/v1/users | Tạo tài khoản giảng viên | UC-02; BR-002, BR-004 | ADMIN ALL | user-service | Thấp |
| API-005 | POST /api/v1/users/{userId}/disable | Khóa tài khoản | UC-02; BR-004 | ADMIN ALL | user-service | Thấp |
| API-006 | POST /api/v1/users/{userId}/enable | Mở lại tài khoản | UC-02; BR-004 | ADMIN ALL | user-service | Thấp |
| API-007 | GET /api/v1/courses | Tìm khóa học | UC-03, UC-04; BR-005, BR-007, BR-008 | ADMIN ALL, INSTRUCTOR ALL, STUDENT ALL | course-service | Thấp |
| API-008 | GET /api/v1/courses/{id} | Xem khóa học và mục lục | UC-03, UC-04; BR-005, BR-007, BR-008, BR-016 | ADMIN ALL, INSTRUCTOR ALL, STUDENT ALL, SERVICE ALL | course-service | Thấp |
| API-009 | POST /api/v1/courses | Tạo khóa học nháp | UC-03; BR-005, BR-006, BR-008 | INSTRUCTOR OWN | course-service | Thấp |
| API-010 | PUT /api/v1/courses/{id} | Sửa tên, mô tả | UC-03; BR-006, BR-007, BR-009 | INSTRUCTOR OWN | course-service | Thấp |
| API-011 | POST /api/v1/courses/{id}/publish | Xuất bản khóa học | UC-03; BR-007, BR-008, BR-009, BR-030 | INSTRUCTOR OWN | course-service | Thấp |
| API-012 | POST /api/v1/courses/{id}/archive | Lưu trữ khóa học | UC-02, UC-03; BR-007, BR-008 | ADMIN ALL, INSTRUCTOR OWN | course-service | Thấp |
| API-013 | POST /api/v1/courses/{id}/chapters | Thêm chương | UC-03; BR-005, BR-007, BR-009 | INSTRUCTOR OWN | course-service | Thấp |
| API-014 | PUT /api/v1/chapters/{id} | Sửa tên, thứ tự chương | UC-03; BR-005, BR-007, BR-009 | INSTRUCTOR OWN | course-service | Thấp |
| API-015 | DELETE /api/v1/chapters/{id} | Xóa chương không còn bài học | UC-03; BR-005, BR-007, BR-009 | INSTRUCTOR OWN | course-service | Thấp |
| API-016 | POST /api/v1/chapters/{id}/lessons | Thêm bài học | UC-03; BR-005, BR-007, BR-009, BR-010 | INSTRUCTOR OWN | course-service | Thấp |
| API-017 | GET /api/v1/lessons/{id} | Xem nội dung bài học | UC-03, UC-05; BR-010, BR-016 | ADMIN ALL, INSTRUCTOR OWN, STUDENT OWN | course-service | Thấp |
| API-018 | PUT /api/v1/lessons/{id} | Sửa nội dung bài học | UC-03; BR-007, BR-009, BR-010 | INSTRUCTOR OWN | course-service | Thấp |
| API-019 | DELETE /api/v1/lessons/{id} | Xóa bài học khi khóa còn nháp | UC-03; BR-005, BR-007, BR-009 | INSTRUCTOR OWN | course-service | Thấp |
| API-020 | POST /api/v1/enrollments | Ghi danh hoặc ghi danh lại | UC-04; BR-008, BR-011, BR-012, BR-014, BR-029 | STUDENT OWN | enrollment-service | Thấp |
| API-021 | GET /api/v1/enrollments | Danh sách ghi danh | UC-02, UC-03, UC-05; BR-007, BR-011, BR-015 | ADMIN ALL, INSTRUCTOR OWN, STUDENT OWN | enrollment-service | Thấp |
| API-022 | GET /api/v1/enrollments/{id} | Xem một ghi danh | UC-02, UC-03, UC-05; BR-007, BR-011, BR-015, BR-026 | ADMIN ALL, INSTRUCTOR OWN, STUDENT OWN | enrollment-service | Thấp |
| API-023 | POST /api/v1/enrollments/{id}/cancel | Hủy ghi danh | UC-05; BR-013, BR-014 | STUDENT OWN | enrollment-service | Thấp |
| API-024 | GET /api/v1/course-progress | Danh sách tiến độ | UC-02, UC-03, UC-05; BR-007, BR-017 | ADMIN ALL, INSTRUCTOR OWN, STUDENT OWN | progress-service | Thấp |
| API-025 | GET /api/v1/course-progress/{enrollmentId} | Xem tiến độ của một ghi danh | UC-02, UC-03, UC-05; BR-007, BR-017 | ADMIN ALL, INSTRUCTOR OWN, STUDENT OWN | progress-service | Thấp |
| API-026 | POST /api/v1/course-progress/{enrollmentId}/complete-lesson | Đánh dấu hoàn thành bài học (gọi lại vẫn 200) | UC-05; BR-017, BR-018, BR-019, BR-029 | STUDENT OWN | progress-service | Thấp |
| API-027 | POST /api/v1/assessments | Tạo bài kiểm tra nháp cho khóa | UC-06; BR-007, BR-020, BR-021, BR-022, BR-023 | INSTRUCTOR OWN | assessment-service | Thấp |
| API-028 | GET /api/v1/assessments | Danh sách bài kiểm tra | UC-06, UC-07; BR-007, BR-016, BR-020 | ADMIN ALL, INSTRUCTOR OWN, STUDENT OWN | assessment-service | Thấp |
| API-029 | GET /api/v1/assessments/{id} | Xem đề và kết quả của mình | UC-06, UC-07; BR-007, BR-016, BR-020, BR-021, BR-022 | ADMIN ALL, INSTRUCTOR OWN, STUDENT OWN | assessment-service | Thấp |
| API-030 | PUT /api/v1/assessments/{id} | Sửa tên, mức đạt, số lượt | UC-06; BR-007, BR-023 | INSTRUCTOR OWN | assessment-service | Thấp |
| API-031 | POST /api/v1/assessments/{id}/publish | Mở bài kiểm tra | UC-06; BR-007, BR-020, BR-023 | INSTRUCTOR OWN | assessment-service | Thấp |
| API-032 | POST /api/v1/assessments/{id}/questions | Thêm câu hỏi | UC-06; BR-007, BR-020, BR-021 | INSTRUCTOR OWN | assessment-service | Thấp |
| API-033 | PUT /api/v1/questions/{id} | Sửa câu hỏi và phương án | UC-06; BR-007, BR-020, BR-021 | INSTRUCTOR OWN | assessment-service | Thấp |
| API-034 | DELETE /api/v1/questions/{id} | Xóa câu hỏi | UC-06; BR-007, BR-020 | INSTRUCTOR OWN | assessment-service | Thấp |
| API-035 | POST /api/v1/assessments/{id}/attempts | Nộp bài và nhận điểm | UC-07; BR-016, BR-021, BR-022, BR-024, BR-025, BR-029, BR-030 | STUDENT OWN | assessment-service | Thấp |
| API-036 | GET /api/v1/attempts | Danh sách lượt làm bài | UC-02, UC-06, UC-07; BR-007, BR-020, BR-022 | ADMIN ALL, INSTRUCTOR OWN, STUDENT OWN | assessment-service | Thấp |
| API-037 | GET /api/v1/attempts/{id} | Xem một lượt làm bài | UC-02, UC-06, UC-07; BR-007, BR-020, BR-022 | ADMIN ALL, INSTRUCTOR OWN, STUDENT OWN | assessment-service | Thấp |
| API-038 | GET /api/v1/notifications | Thông báo của mình | UC-08; BR-027, BR-028 | STUDENT OWN | notification-service | Thấp |
| API-039 | POST /api/v1/notifications/{id}/read | Đánh dấu đã đọc (gọi lại vẫn 200) | UC-08; BR-028 | STUDENT OWN | notification-service | Thấp |

## Đặc tả hành động

### API-004 Tạo tài khoản giảng viên
- Thay đổi: tạo tài khoản Keycloak với vai trò INSTRUCTOR và mật khẩu tạm, rồi lưu `users`. Lưu `users` lỗi thì xóa tài khoản Keycloak vừa tạo.
- Gọi lại: 409 USER_EMAIL_EXISTS. Mật khẩu tạm không lưu và không ghi log.

### API-005, API-006 Khóa, mở tài khoản
- Điều kiện: khóa từ ACTIVE, mở từ DISABLED; ADMIN không tự khóa mình. Gọi lại: 409.
- Thay đổi: đổi ở Keycloak trước, rồi đổi `users.status`. Khóa thì hủy phiên đăng nhập; token đã cấp còn dùng được tới khi hết hạn, tối đa 15 phút.

### API-011 Xuất bản khóa học
- Điều kiện: DRAFT và có ít nhất một bài học. Khóa dòng `courses` khi xuất bản và khi thêm, xóa chương hoặc bài, nên danh sách bài không đổi giữa chừng.
- Thay đổi: PUBLISHED, `published_at`; ghi outbox `course.course.published.v1`. Gọi lại: 409.

### API-012 Lưu trữ khóa học
- Điều kiện: PUBLISHED. Thay đổi: ARCHIVED. Không ghi danh mới; người đang học vẫn học và làm bài. Gọi lại: 409. Không khôi phục được.

### API-020 Ghi danh
- Điều kiện: khóa PUBLISHED, hỏi course-service qua HTTP trước khi mở transaction.
- Chưa có ghi danh: tạo ACTIVE, trả 201. Đang CANCELLED: chuyển ACTIVE, trả 200. Nếu trong lúc hủy đã đủ cả hai điều kiện hoàn thành thì chuyển thẳng COMPLETED. Đang ACTIVE hoặc COMPLETED: 409.
- Tác động: ghi outbox `enrollment.enrollment.status-changed.v1` cùng transaction. Hai yêu cầu cùng lúc: unique cho một yêu cầu thành công, yêu cầu kia nhận 409.
- course-service không phản hồi: 503, không tạo ghi danh.

### API-023 Hủy ghi danh
- Điều kiện: ACTIVE. Thay đổi: CANCELLED, `cancelled_at`; ghi outbox. Tiến độ và lượt làm bài được giữ. Gọi lại: 409.

### API-026 Hoàn thành bài học
- Điều kiện: bài thuộc khóa; ghi danh không ở trạng thái CANCELLED.
- Thay đổi: thêm `lesson_completions` nếu chưa có. Khóa dòng `course_progress` để hai bài cuối đánh dấu cùng lúc vẫn chỉ phát một sự kiện.
- Học hết bài lần đầu: ghi `completed_at` và outbox `progress.course-progress.completed.v1`. Gọi lại: 200, không đổi gì.

### API-031 Mở bài kiểm tra
- Điều kiện: DRAFT và có ít nhất một câu hỏi. Khóa dòng `assessments` khi mở bài và khi sửa câu hỏi. Thay đổi: PUBLISHED. Gọi lại: 409 ASSESSMENT_LOCKED.

### API-035 Nộp bài
- Điều kiện: bài PUBLISHED; học viên của khóa và chưa hủy ghi danh; còn lượt.
- Thay đổi: chấm, lưu `attempts`, `attempt_answers` và outbox `assessment.attempt.graded.v1` trong một transaction. Câu bỏ trống tính là sai.
- Gửi lại cùng `Idempotency-Key` và cùng nội dung: trả 201 với kết quả cũ, không tốn lượt. Cùng key khác nội dung: 409.
- Hai lượt nộp cùng lúc với key khác nhau: khóa dòng `enrollment_snapshots` để đánh số lượt lần lượt.

### Hoàn thành khóa (không có endpoint)
- enrollment-service nhận hai sự kiện từ progress-service và assessment-service (chỉ khi `passed = true`), ghi thời điểm tương ứng. Đủ cả hai và đang ACTIVE thì chuyển COMPLETED và ghi outbox. Thứ tự nhận không quan trọng.
- Khóa chưa có bài kiểm tra đã mở thì học viên chưa thể hoàn thành khóa.

### Thông báo (không có endpoint)
- notification-service tạo ENROLLED, CANCELLED, COMPLETED từ sự kiện ghi danh và ASSESSMENT_GRADED từ sự kiện chấm bài. Sự kiện trùng bị bỏ qua nhờ `processed_messages`.

## Job

| Job | Service | Lịch | Khi lỗi |
|---|---|---|---|
| Gửi outbox lên Kafka | course, enrollment, progress, assessment | Mỗi giây | Giữ lại và thử tiếp; cảnh báo khi sự kiện nằm quá 5 phút |

Service nhận sự kiện thử lại có giới hạn; hết lượt thì chuyển sang topic `<topic>.<service>.dlt` và phát cảnh báo.

## Lỗi nghiệp vụ

Lỗi 400 VALIDATION_FAILED, 401 UNAUTHENTICATED và 403 ACCESS_DENIED áp dụng cho mọi endpoint, xem file OpenAPI.

| API | errorCode | Status | Khi nào | Client nên làm gì |
|---|---|---|---|---|
| API-003 | USER_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-004 | USER_EMAIL_EXISTS | 409 | Email đã có tài khoản | Báo người dùng đổi email |
| API-004 | DEPENDENCY_UNAVAILABLE | 503 | Service hoặc hệ thống phụ thuộc không phản hồi | Thử lại sau |
| API-005 | USER_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-005 | USER_STATUS_CONFLICT | 409 | Tài khoản đã ở trạng thái này | Tải lại tài khoản |
| API-005 | USER_CANNOT_DISABLE_SELF | 422 | Không được tự khóa tài khoản của mình | Ẩn nút khóa |
| API-005 | DEPENDENCY_UNAVAILABLE | 503 | Service hoặc hệ thống phụ thuộc không phản hồi | Thử lại sau |
| API-006 | USER_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-006 | USER_STATUS_CONFLICT | 409 | Tài khoản đã ở trạng thái này | Tải lại tài khoản |
| API-006 | DEPENDENCY_UNAVAILABLE | 503 | Service hoặc hệ thống phụ thuộc không phản hồi | Thử lại sau |
| API-008 | COURSE_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-010 | COURSE_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-010 | VERSION_CONFLICT | 409 | version gửi lên đã cũ | Tải lại rồi sửa |
| API-010 | COURSE_STATUS_CONFLICT | 409 | Trạng thái khóa học không cho phép | Tải lại khóa học |
| API-011 | COURSE_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-011 | COURSE_STATUS_CONFLICT | 409 | Trạng thái khóa học không cho phép | Tải lại khóa học |
| API-011 | COURSE_EMPTY | 422 | Khóa chưa có bài học nào | Nhắc thêm bài học |
| API-012 | COURSE_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-012 | COURSE_STATUS_CONFLICT | 409 | Trạng thái khóa học không cho phép | Tải lại khóa học |
| API-013 | COURSE_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-013 | COURSE_STRUCTURE_LOCKED | 409 | Khóa đã xuất bản, không thêm hoặc xóa chương và bài học | Ẩn nút thêm, xóa |
| API-014 | CHAPTER_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-014 | VERSION_CONFLICT | 409 | version gửi lên đã cũ | Tải lại rồi sửa |
| API-014 | COURSE_STATUS_CONFLICT | 409 | Trạng thái khóa học không cho phép | Tải lại khóa học |
| API-015 | CHAPTER_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-015 | COURSE_STRUCTURE_LOCKED | 409 | Khóa đã xuất bản, không thêm hoặc xóa chương và bài học | Ẩn nút thêm, xóa |
| API-015 | CHAPTER_NOT_EMPTY | 409 | Chương còn bài học | Nhắc xóa bài học trước |
| API-016 | CHAPTER_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-016 | COURSE_STRUCTURE_LOCKED | 409 | Khóa đã xuất bản, không thêm hoặc xóa chương và bài học | Ẩn nút thêm, xóa |
| API-017 | LESSON_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-018 | LESSON_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-018 | VERSION_CONFLICT | 409 | version gửi lên đã cũ | Tải lại rồi sửa |
| API-018 | COURSE_STATUS_CONFLICT | 409 | Trạng thái khóa học không cho phép | Tải lại khóa học |
| API-019 | LESSON_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-019 | COURSE_STRUCTURE_LOCKED | 409 | Khóa đã xuất bản, không thêm hoặc xóa chương và bài học | Ẩn nút thêm, xóa |
| API-020 | ENROLLMENT_EXISTS | 409 | Đang học hoặc đã hoàn thành khóa này | Mở khóa học |
| API-020 | ENROLLMENT_COURSE_NOT_OPEN | 422 | Khóa không tồn tại, chưa xuất bản hoặc đã lưu trữ | Quay về danh sách khóa học |
| API-020 | DEPENDENCY_UNAVAILABLE | 503 | Service hoặc hệ thống phụ thuộc không phản hồi | Thử lại sau |
| API-022 | ENROLLMENT_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-023 | ENROLLMENT_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-023 | ENROLLMENT_STATUS_CONFLICT | 409 | Đã hủy hoặc đã hoàn thành | Tải lại ghi danh |
| API-025 | COURSE_PROGRESS_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-026 | COURSE_PROGRESS_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-026 | ENROLLMENT_NOT_ACTIVE | 409 | Ghi danh đã hủy | Mời ghi danh lại |
| API-026 | LESSON_NOT_IN_COURSE | 422 | Bài học không thuộc khóa này | Tải lại khóa học |
| API-027 | ASSESSMENT_EXISTS | 409 | Khóa đã có bài kiểm tra | Mở bài kiểm tra hiện có |
| API-027 | ASSESSMENT_COURSE_INVALID | 422 | Khóa không tồn tại, không phải của mình hoặc đã lưu trữ | Chọn khóa khác |
| API-027 | DEPENDENCY_UNAVAILABLE | 503 | Service hoặc hệ thống phụ thuộc không phản hồi | Thử lại sau |
| API-029 | ASSESSMENT_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-030 | ASSESSMENT_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-030 | VERSION_CONFLICT | 409 | version gửi lên đã cũ | Tải lại rồi sửa |
| API-030 | ASSESSMENT_LOCKED | 409 | Bài kiểm tra đã mở, không sửa được nữa | Tải lại bài kiểm tra |
| API-031 | ASSESSMENT_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-031 | ASSESSMENT_LOCKED | 409 | Bài kiểm tra đã mở, không sửa được nữa | Tải lại bài kiểm tra |
| API-031 | ASSESSMENT_EMPTY | 422 | Chưa có câu hỏi nào | Nhắc thêm câu hỏi |
| API-032 | ASSESSMENT_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-032 | ASSESSMENT_LOCKED | 409 | Bài kiểm tra đã mở, không sửa được nữa | Tải lại bài kiểm tra |
| API-032 | QUESTION_LIMIT_REACHED | 422 | Đã đủ 100 câu | Ẩn nút thêm |
| API-033 | QUESTION_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-033 | VERSION_CONFLICT | 409 | version gửi lên đã cũ | Tải lại rồi sửa |
| API-033 | ASSESSMENT_LOCKED | 409 | Bài kiểm tra đã mở, không sửa được nữa | Tải lại bài kiểm tra |
| API-034 | QUESTION_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-034 | ASSESSMENT_LOCKED | 409 | Bài kiểm tra đã mở, không sửa được nữa | Tải lại bài kiểm tra |
| API-035 | ASSESSMENT_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-035 | IDEMPOTENCY_KEY_REUSED | 409 | Cùng key, khác nội dung | Tạo key mới |
| API-035 | ATTEMPT_ANSWER_INVALID | 422 | Câu hỏi hoặc phương án không thuộc bài này | Tải lại đề |
| API-035 | ATTEMPT_LIMIT_REACHED | 422 | Đã hết số lượt làm | Ẩn nút làm bài |
| API-037 | ATTEMPT_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
| API-039 | NOTIFICATION_NOT_FOUND | 404 | Không tồn tại hoặc ngoài phạm vi dữ liệu | Quay về danh sách |
