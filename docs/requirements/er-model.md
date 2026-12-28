# ER Model: Nền tảng học trực tuyến

- Phiên bản 1.0.0, 28/12/2026. Đã duyệt ngày 28/12/2026 cùng `plan.md`
- Loại dự án: LARGE (đề tài bắt buộc microservices). Mọi entity ở mức linh hoạt L0, xem bảng biến động trong `business-requirements.md`
- Mọi bảng còn có `id`, `created_at`, `updated_at`, `version` theo `BaseEntity`, không liệt kê lại. Ngoại lệ: `processed_messages`

| Service | Entity nghiệp vụ | Bản sao nhận qua sự kiện | Bảng kỹ thuật |
|---|---|---|---|
| user-service | users | | |
| course-service | courses, chapters, lessons | enrollment_snapshots | outbox_events, processed_messages |
| enrollment-service | enrollments | | outbox_events, processed_messages |
| progress-service | course_progress, lesson_completions | course_lessons | outbox_events, processed_messages |
| assessment-service | assessments, questions, question_options, attempts, attempt_answers | enrollment_snapshots | outbox_events, processed_messages |
| notification-service | notifications | | processed_messages |

## Sơ đồ trong từng service

```mermaid
erDiagram
    courses ||--o{ chapters : contains
    chapters ||--o{ lessons : contains
    courses ||--o{ enrollment_snapshots : opened_to
    course_progress ||--o{ lesson_completions : counts
    assessments ||--o{ questions : contains
    questions ||--|{ question_options : offers
    assessments ||--o{ attempts : taken_as
    attempts ||--o{ attempt_answers : records
    questions ||--o{ attempt_answers : answered_in
    question_options ||--o{ attempt_answers : chosen_in
    users
    enrollments
    notifications
```

`users`, `enrollments` và `notifications` đứng riêng vì mỗi service chỉ có một entity; quan hệ của chúng nằm ở bảng dưới.

## Tham chiếu giữa các service (chỉ lưu ID, không có khóa ngoại)

Mọi `student_id`, `instructor_id` là ID tài khoản Keycloak, bằng `users.keycloak_user_id`.

| Từ | Tới | Ý nghĩa | BR |
|---|---|---|---|
| courses.instructor_id | users | Giảng viên sở hữu khóa | BR-007 |
| enrollments | users, courses | Ai học khóa nào | BR-011 |
| course_progress | enrollments, courses | Tiến độ của ghi danh nào | BR-017 |
| lesson_completions, course_lessons | lessons | Bài nào đã học, khóa có bài nào | BR-017 |
| assessments | courses | Bài kiểm tra của khóa nào | BR-021 |
| attempts | enrollments, users | Ai làm bài | BR-020 |
| notifications | users, courses | Báo cho ai về khóa nào | BR-027 |

## Entity

| Entity | Mục đích | Trạng thái, luồng | Cách xóa | BR |
|---|---|---|---|---|
| users | Hồ sơ của tài khoản Keycloak | ACTIVE ↔ DISABLED | Không xóa, chuyển DISABLED | BR-001 đến BR-004 |
| courses | Khóa học | DRAFT → PUBLISHED → ARCHIVED | Không xóa | BR-005 đến BR-009 |
| chapters | Chương | không | Xóa thật khi khóa còn DRAFT và chương không còn bài | BR-005, BR-009 |
| lessons | Bài học | không | Xóa thật khi khóa còn DRAFT | BR-005, BR-009, BR-010 |
| enrollments | Ghi danh, một dòng cho mỗi cặp học viên và khóa | ACTIVE ↔ CANCELLED; ACTIVE → COMPLETED | Không xóa | BR-011 đến BR-015, BR-026 |
| course_progress | Tiến độ của một ghi danh | không | Không xóa, giữ lại khi hủy ghi danh | BR-014, BR-017 |
| lesson_completions | Bài đã hoàn thành | không | Không xóa | BR-017 đến BR-019 |
| assessments | Bài kiểm tra cuối khóa | DRAFT → PUBLISHED | Không xóa | BR-020 đến BR-023 |
| questions | Câu hỏi | không | Xóa thật khi bài còn DRAFT | BR-020, BR-021 |
| question_options | Phương án trả lời | không | Xóa theo câu hỏi, khi bài còn DRAFT | BR-021 |
| attempts | Một lượt làm bài đã chấm | không, tạo ra là đã chấm xong | Không xóa | BR-020, BR-022, BR-024, BR-025 |
| attempt_answers | Câu trả lời trong lượt làm | không | Không xóa | BR-020, BR-025 |
| notifications | Thông báo trong ứng dụng | không, có thời điểm đã đọc | Không xóa | BR-027, BR-028 |

## Cột chi tiết

Đề tài không nêu lượng dữ liệu. Giả định dưới 10.000 học viên, 100.000 ghi danh mỗi năm và giữ toàn bộ.

### user-service

**users**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| keycloak_user_id | uuid | không | có | Tài khoản Keycloak. Đây là `userId` ở API | BR-001 |
| email | varchar(254) | không | có | **Dữ liệu cá nhân**, lưu chữ thường; bản sao từ Keycloak | BR-001 |
| full_name | varchar(200) | không | không | **Dữ liệu cá nhân**; bản sao từ Keycloak | BR-001 |
| role | varchar(20) | không | không | ADMIN, INSTRUCTOR, STUDENT; để tìm kiếm. Quyền thật lấy từ token | BR-002 |
| status | varchar(20) | không | không | ACTIVE, DISABLED; mặc định ACTIVE | BR-004 |

### course-service

**courses**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| instructor_id | uuid | không | không | Lấy từ token khi tạo, không đổi; có index | BR-007 |
| instructor_name | varchar(200) | không | không | Chụp lại lúc tạo để hiển thị | BR-005 |
| title | varchar(200) | không | không | Tên khóa, cho phép trùng | BR-005 |
| description | varchar(5000) | có | không | Mô tả | BR-005 |
| status | varchar(20) | không | không | DRAFT, PUBLISHED, ARCHIVED; mặc định DRAFT; có index | BR-008 |
| published_at | timestamptz | có | không | Có khi đã xuất bản | BR-008 |
| archived_at | timestamptz | có | không | Có khi ARCHIVED | BR-008 |

**chapters**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| course_id | uuid | không | không | FK courses, xóa cha: RESTRICT; có index | BR-005 |
| title | varchar(200) | không | không | Tên chương | BR-005 |
| sort_order | integer | không | không | Từ 1; trùng thì xếp theo `created_at` | BR-005 |

**lessons**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| chapter_id | uuid | không | không | FK chapters, xóa cha: RESTRICT; có index | BR-005 |
| title | varchar(200) | không | không | Tên bài | BR-005 |
| content | text | có | không | Văn bản, tối đa 50.000 ký tự | BR-010 |
| video_url | varchar(500) | có | không | Link https. Check: có `content` hoặc `video_url` | BR-010 |
| sort_order | integer | không | không | Như chapters | BR-005 |

**enrollment_snapshots** (có ở course-service và assessment-service, cùng cấu trúc, mỗi service giữ bản riêng)

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| enrollment_id | uuid | không | có | Ghi danh ở enrollment-service | BR-016 |
| course_id | uuid | không | unique cùng student_id | Ở course-service là FK courses, RESTRICT | BR-016 |
| student_id | uuid | không | unique cùng course_id | Học viên | BR-016 |
| status | varchar(20) | không | không | ACTIVE, CANCELLED, COMPLETED. Chỉ CANCELLED là không được vào học | BR-016 |
| status_version | integer | không | không | Bỏ qua sự kiện có giá trị nhỏ hơn | BR-029 |

Riêng assessment-service có thêm `course_title varchar(200)` và `student_name varchar(200)` để hiển thị và tạo sự kiện kết quả.

### enrollment-service

**enrollments**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| student_id | uuid | không | unique cùng course_id | Lấy từ token | BR-011 |
| student_name | varchar(200) | không | không | **Dữ liệu cá nhân**; chụp lại từ token để giảng viên nhận ra học viên | BR-007 |
| course_id | uuid | không | unique cùng student_id | Khóa học, có index | BR-011 |
| course_title | varchar(200) | không | không | Chụp lại lúc ghi danh | BR-011 |
| instructor_id | uuid | không | không | Chụp lại để lọc OWN cho giảng viên, có index | BR-007 |
| status | varchar(20) | không | không | ACTIVE, CANCELLED, COMPLETED; có index | BR-015 |
| status_version | integer | không | không | Từ 1, tăng mỗi lần đổi trạng thái | BR-029 |
| enrolled_at | timestamptz | không | không | Lần ghi danh gần nhất | BR-011 |
| cancelled_at | timestamptz | có | không | Có khi CANCELLED; xóa khi ghi danh lại | BR-013 |
| lessons_completed_at | timestamptz | có | không | Từ sự kiện của progress-service | BR-026 |
| assessment_passed_at | timestamptz | có | không | Từ sự kiện của assessment-service, giữ lần đạt đầu tiên | BR-026 |
| completed_at | timestamptz | có | không | Có khi COMPLETED | BR-026 |

### progress-service

**course_lessons** (bản sao từ sự kiện xuất bản khóa)

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| course_id | uuid | không | unique cùng lesson_id | Khóa học | BR-017 |
| lesson_id | uuid | không | unique cùng course_id | Bài học; danh sách không đổi sau khi xuất bản | BR-009, BR-017 |

**course_progress**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| enrollment_id | uuid | không | có | Ghi danh ở enrollment-service | BR-017 |
| course_id | uuid | không | không | Khóa học, có index | BR-017 |
| student_id | uuid | không | không | Lọc OWN cho học viên, có index | BR-017 |
| instructor_id | uuid | không | không | Lọc OWN cho giảng viên, có index | BR-007 |
| enrollment_status | varchar(20) | không | không | ACTIVE, CANCELLED, COMPLETED | BR-014 |
| status_version | integer | không | không | Bỏ qua sự kiện có giá trị nhỏ hơn | BR-029 |
| completed_at | timestamptz | có | không | Lúc học hết bài; chỉ ghi một lần | BR-026 |

Số bài đã học và phần trăm không lưu, luôn đếm từ `lesson_completions` và `course_lessons`.

**lesson_completions**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| course_progress_id | uuid | không | unique cùng lesson_id | FK course_progress, RESTRICT | BR-019 |
| lesson_id | uuid | không | unique cùng course_progress_id | Bài học | BR-018, BR-019 |
| completed_at | timestamptz | không | không | Lần đánh dấu đầu tiên | BR-018 |

### assessment-service

**assessments**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| course_id | uuid | không | có | Mỗi khóa một bài | BR-021 |
| instructor_id | uuid | không | không | Đã kiểm tra với course-service lúc tạo; có index | BR-007 |
| title | varchar(200) | không | không | Tên bài | BR-020 |
| pass_score | integer | không | không | 1 đến 100, mặc định 70 | BR-022, BR-023 |
| max_attempts | integer | không | không | 1 đến 10, mặc định 3 | BR-022, BR-023 |
| status | varchar(20) | không | không | DRAFT, PUBLISHED; mặc định DRAFT | BR-023 |
| published_at | timestamptz | có | không | Có khi PUBLISHED | BR-023 |

**questions**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| assessment_id | uuid | không | không | FK assessments, RESTRICT; có index | BR-020 |
| content | varchar(2000) | không | không | Nội dung câu hỏi | BR-020 |
| sort_order | integer | không | không | Như chapters | BR-020 |

**question_options**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| question_id | uuid | không | unique khi is_correct = true | FK questions, xóa cha: CASCADE; có index | BR-021 |
| content | varchar(1000) | không | không | Nội dung phương án | BR-021 |
| is_correct | boolean | không | không | Mỗi câu có đúng một phương án đúng | BR-021 |
| sort_order | integer | không | không | Theo thứ tự gửi lên | BR-021 |

**attempts**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| assessment_id | uuid | không | unique cùng student_id, attempt_number | FK assessments, RESTRICT | BR-020 |
| enrollment_id | uuid | không | không | Để gửi trong sự kiện kết quả | BR-024 |
| student_id | uuid | không | như trên | Có index | BR-020 |
| student_name | varchar(200) | không | không | **Dữ liệu cá nhân**; chụp lại | BR-007 |
| attempt_number | integer | không | như trên | Từ 1 tới `max_attempts` | BR-022 |
| correct_count | integer | không | không | Số câu đúng; lặp với attempt_answers, lưu cùng transaction | BR-020 |
| total_questions | integer | không | không | Số câu của đề, lớn hơn 0 | BR-020 |
| score | numeric(5,2) | không | không | correct_count × 100 / total_questions, làm tròn 2 chữ số | BR-022 |
| pass_score | integer | không | không | Mức đạt đã áp dụng | BR-022 |
| passed | boolean | không | không | So bằng số nguyên: correct_count × 100 ≥ pass_score × total_questions | BR-022 |
| submitted_at | timestamptz | không | không | Lúc nộp | BR-020 |
| idempotency_key | varchar(100) | không | unique cùng student_id | Giá trị header | BR-029 |
| request_hash | varchar(64) | không | không | SHA-256 của mã bài và câu trả lời | BR-029 |

**attempt_answers**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| attempt_id | uuid | không | unique cùng question_id | FK attempts, RESTRICT | BR-025 |
| question_id | uuid | không | unique cùng attempt_id | FK questions, RESTRICT | BR-025 |
| question_option_id | uuid | không | không | FK question_options, RESTRICT | BR-025 |
| is_correct | boolean | không | không | Kết quả chấm | BR-025 |

Không chụp lại nội dung câu hỏi, vì đề đã mở thì không sửa được nữa (AS-4).

### notification-service

**notifications**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| user_id | uuid | không | không | Người nhận, có index cùng created_at | BR-028 |
| type | varchar(20) | không | không | ENROLLED, CANCELLED, COMPLETED, ASSESSMENT_GRADED | BR-027, BR-028 |
| course_id | uuid | không | không | Khóa học | BR-027 |
| course_title | varchar(200) | không | không | Để tạo nội dung | BR-027 |
| score | numeric(5,2) | có | không | Chỉ có với ASSESSMENT_GRADED | BR-027 |
| passed | boolean | có | không | Chỉ có với ASSESSMENT_GRADED | BR-027 |
| read_at | timestamptz | có | không | Null là chưa đọc | BR-028 |

### Bảng kỹ thuật

**outbox_events**

| Cột | Kiểu | Null | Unique | Quy tắc / ý nghĩa | BR |
|---|---|---|---|---|---|
| topic | varchar(200) | không | không | Tên topic Kafka | BR-030 |
| message_key | varchar(100) | không | không | ID aggregate | BR-030 |
| payload | jsonb | không | không | Theo `contracts/events` | BR-030 |
| published_at | timestamptz | có | không | Null là chưa gửi, có index một phần | BR-030 |

**processed_messages**: `message_id uuid` là khóa chính, `processed_at timestamptz`. Ghi cùng transaction với nghiệp vụ (BR-029, BR-030).

## Cách mô hình xử lý rủi ro ở mục 9 của đề tài

| Rủi ro | Cách xử lý |
|---|---|
| Phân quyền sai giữa học viên và giảng viên | `student_id` và `instructor_id` có sẵn ở mọi bảng cần lọc, nên phạm vi OWN lọc ngay trong câu truy vấn |
| Tiến độ ghi nhận lặp | Unique theo ghi danh và bài học; phần trăm luôn đếm lại, không cộng dồn |
| Kết quả kiểm tra không nhất quán | Lượt làm, câu trả lời và sự kiện outbox lưu trong một transaction; unique theo số lượt và theo idempotency key |

## Giới hạn đã biết

- Thêm bài học vào khóa đã xuất bản: phải định nghĩa lại tiến độ của người đang học.
- Nhiều bài kiểm tra mỗi khóa, câu hỏi nhiều đáp án hoặc tự luận, giới hạn giờ, sửa đề đã mở: chưa thiết kế.
- Tên khóa và tên học viên ở service khác là bản chụp, không tự đổi theo khi tên gốc đổi.
- Học viên đăng ký ở Keycloak chỉ xuất hiện trong danh sách tài khoản sau lần đầu gọi `/users/me`.
