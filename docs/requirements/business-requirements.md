# Sổ yêu cầu nghiệp vụ: Nền tảng học trực tuyến

- Phiên bản 1.0, 28/12/2026
- Nguồn: `04_Online_Learning.docx` (viết tắt "ĐT", số đi kèm là số mục trong đề tài)
- `FACT`: đề tài đã ghi. `FACT (duyệt 28/12/2026)`: AI đề xuất, chủ dự án đã chọn "Duyệt tất cả".

## 1. Yêu cầu

| Mã | Yêu cầu | Loại | Nguồn | Tính chắc chắn | Biến động | Trạng thái | Phần ER liên quan |
|---|---|---|---|---|---|---|---|
| BR-001 | Quản lý tài khoản học viên, giảng viên, quản trị | Dữ liệu | ĐT 3 | FACT | Thấp | ACTIVE | users |
| BR-002 | Ba vai trò ADMIN, INSTRUCTOR, STUDENT; mỗi tài khoản một vai trò | Quyền | Quy tắc 1 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | users.role |
| BR-003 | Học viên tự đăng ký tài khoản | Hành động | Quy tắc 2 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | users |
| BR-004 | ADMIN tạo tài khoản giảng viên, khóa và mở tài khoản | Hành động | Quy tắc 2 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | users.status |
| BR-005 | Quản lý khóa học, chương và bài học | Dữ liệu | ĐT 3 | FACT | Thấp | ACTIVE | courses, chapters, lessons |
| BR-006 | Giảng viên tạo khóa học và nội dung | Hành động | ĐT 4.1 | FACT | Thấp | ACTIVE | courses |
| BR-007 | Giảng viên chỉ quản lý khóa của mình, gồm học viên và bài kiểm tra của khóa đó | Quyền | Quy tắc 3; ĐT 9 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | instructor_id ở courses, enrollments, course_progress, assessments |
| BR-008 | Khóa học đi từ nháp, đã xuất bản tới lưu trữ. Khóa lưu trữ ngừng nhận ghi danh, người đang học vẫn học tiếp | Quy tắc | Quy tắc 3 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | courses.status |
| BR-009 | Khóa đã xuất bản sửa được nội dung, không thêm hoặc xóa chương và bài học | Quy tắc | Quy tắc 4 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | chapters, lessons |
| BR-010 | Nội dung bài học là văn bản và link video, không tải file lên | Dữ liệu | Quy tắc 5 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | lessons |
| BR-011 | Học viên ghi danh khóa học | Hành động | ĐT 3, 4.2 | FACT | Thấp | ACTIVE | enrollments |
| BR-012 | Ghi danh miễn phí, không cần duyệt, không giới hạn số học viên | Quy tắc | Quy tắc 6 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | enrollments |
| BR-013 | Hủy ghi danh | Hành động | ĐT 3 | FACT | Thấp | ACTIVE | enrollments.status |
| BR-014 | Học viên tự hủy khi chưa hoàn thành khóa; ghi danh lại thì học tiếp tiến độ cũ | Quy tắc | Quy tắc 7 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | enrollments |
| BR-015 | Quản lý trạng thái học | Dữ liệu | ĐT 3 | FACT | Thấp | ACTIVE | enrollments.status |
| BR-016 | Nội dung bài học và đề kiểm tra chỉ dành cho học viên của khóa, giảng viên của khóa và ADMIN; người khác chỉ thấy mục lục | Quyền | Quy tắc 8 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | enrollment_snapshots |
| BR-017 | Theo dõi tiến độ hoàn thành bài học | Dữ liệu | ĐT 3, 4.3 | FACT | Thấp | ACTIVE | course_progress, lesson_completions |
| BR-018 | Học viên tự đánh dấu hoàn thành bài, không bắt buộc theo thứ tự | Quy tắc | Quy tắc 9 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | lesson_completions |
| BR-019 | Tiến độ không được ghi nhận lặp | Quy tắc | ĐT 9 | FACT | Thấp | ACTIVE | lesson_completions |
| BR-020 | Quản lý bài kiểm tra, câu hỏi và kết quả | Dữ liệu | ĐT 3 | FACT | Thấp | ACTIVE | assessments, questions, question_options, attempts, attempt_answers |
| BR-021 | Mỗi khóa một bài cuối khóa, trắc nghiệm một đáp án đúng, chấm tự động, không giới hạn giờ, làm được ngay khi đang ghi danh | Quy tắc | Quy tắc 10 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | assessments, question_options |
| BR-022 | Thang 100, đạt từ 70, tối đa 3 lượt, lấy điểm cao nhất | Quy tắc | Quy tắc 11 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | assessments, attempts |
| BR-023 | Giảng viên đổi được mức đạt và số lượt trước khi mở bài | Quy tắc | Quy tắc 11 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | assessments |
| BR-024 | Chấm bài và phát sự kiện kết quả | Hành động | ĐT 4.4 | FACT | Thấp | ACTIVE | attempts, outbox_events |
| BR-025 | Kết quả kiểm tra phải được lưu nhất quán | Quy tắc | ĐT 9 | FACT | Thấp | ACTIVE | attempts, attempt_answers |
| BR-026 | Hoàn thành khóa khi học hết bài và đạt bài kiểm tra | Quy tắc | Quy tắc 11 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | enrollments |
| BR-027 | Thông báo ghi danh và kết quả | Thông báo | ĐT 3 | FACT | Thấp | ACTIVE | notifications |
| BR-028 | Thông báo hiện trong ứng dụng cho học viên khi ghi danh, hủy, có điểm, hoàn thành khóa; không gửi email | Thông báo | Quy tắc 12 | FACT (duyệt 28/12/2026) | Thấp | ACTIVE | notifications |
| BR-029 | Thao tác có nguy cơ gửi lặp phải idempotent | Phi chức năng | ĐT 7.7 | FACT | Thấp | ACTIVE | attempts.idempotency_key, processed_messages, các ràng buộc unique |
| BR-030 | Mỗi service sở hữu database riêng, sự kiện nghiệp vụ đi qua message broker | Phi chức năng | ĐT 5, 6 | FACT | Thấp | ACTIVE | outbox_events, processed_messages |

Yêu cầu DevOps ở ĐT 7 và 8 không cần lưu dữ liệu nghiệp vụ, nên nằm trong `plan.md`.

## 2. Giả định đã xác nhận ngày 28/12/2026

Phát sinh khi thiết kế chi tiết, chủ dự án xác nhận khi duyệt `plan.md`.

| Mã | Giả định | Vì sao | Nếu chọn khác |
|---|---|---|---|
| AS-1 | ADMIN xem mọi khóa và lưu trữ được, nhưng không tạo hoặc sửa nội dung thay giảng viên | Giữ rõ ai chịu trách nhiệm nội dung | Chỉ đổi quyền ở API |
| AS-2 | ADMIN đặt mật khẩu tạm khi tạo giảng viên; Keycloak bắt đổi ở lần đăng nhập đầu | Hệ thống không gửi email | Cần máy chủ email |
| AS-3 | Người dùng sửa họ tên và email ở trang tài khoản của Keycloak | Chỉ một nơi giữ thông tin đăng nhập | Thêm một API ở user-service |
| AS-4 | Bài kiểm tra đã mở thì không sửa được nữa, kể cả câu hỏi sai | Mọi học viên được chấm theo cùng một đề | Cần thêm phiên bản đề và chấm lại |
| AS-5 | Học viên thấy điểm và số câu đúng, không thấy câu nào sai và đáp án | Còn lượt làm lại | Chỉ thêm field ở API |
| AS-6 | Không có chức năng xóa khóa học; khóa nháp bỏ đi vẫn nằm trong danh sách của giảng viên | Tránh để lại bài kiểm tra mồ côi ở service khác | Thêm API và một sự kiện |
| AS-7 | Học viên đã hoàn thành khóa vẫn xem lại bài và dùng tiếp lượt làm bài còn lại | Kết quả tốt nhất vẫn được giữ | Chỉ đổi điều kiện ở service |

## 3. Thuật ngữ

| Từ trong đề tài | Nghĩa | Tên trong ER |
|---|---|---|
| Tài khoản | Người đăng nhập, do Keycloak giữ mật khẩu | `users` |
| Học viên, giảng viên | Tài khoản có vai trò STUDENT, INSTRUCTOR | `student_id`, `instructor_id` |
| Khóa học, chương, bài học | Nội dung ba cấp | `courses`, `chapters`, `lessons` |
| Ghi danh | Một học viên trong một khóa, tồn tại duy nhất kể cả khi hủy rồi ghi danh lại | `enrollments` |
| Trạng thái học | Trạng thái của ghi danh | `enrollments.status` |
| Tiến độ | Số bài đã học trên tổng số bài của khóa | `course_progress`, `lesson_completions` |
| Bài kiểm tra | Bài trắc nghiệm cuối khóa | `assessments` |
| Kết quả | Một lượt làm bài đã chấm | `attempts` |

## 4. Khác biệt giữa đề tài và AGENTS.md

| Điểm | Đề tài | AGENTS.md | Cách xử lý |
|---|---|---|---|
| Java | 21 | 25 | Java 25, chủ dự án chọn ngày 28/12/2026 |
| Gateway | Spring Cloud Gateway hoặc Nginx | Spring Cloud Gateway | Spring Cloud Gateway |
| Messaging | RabbitMQ hoặc Kafka | Kafka cho sự kiện | Chỉ Kafka, vì mọi luồng ở đây là sự kiện |
| Đăng nhập | Không nêu | LARGE dùng Keycloak | Keycloak |
| Test | JUnit 5 | Theo Spring Boot | JUnit 6, bản đi cùng Spring Boot 4 |

## 5. Bảng biến động (bước 3 của ER-AGENT.md)

Đề tài không có bằng chứng quy tắc nào sẽ đổi thường xuyên, nên mọi dòng ở L0.

| Mã | Điều có thể đổi | Bằng chứng | Khả năng | Ai đổi | Cần hiệu lực | Cần lịch sử | Mức chọn |
|---|---|---|---|---|---|---|---|
| BR-022, BR-023 | Mức đạt, số lượt làm | Quy tắc cho giảng viên đổi theo từng bài | Thấp | INSTRUCTOR | Trước khi mở bài | Không; mỗi lượt lưu mức đạt đã dùng | L0, cột của assessments |
| BR-008, BR-015 | Trạng thái khóa, trạng thái học | Không có; code rẽ nhánh theo từng giá trị | Thấp | - | - | - | L0 |
| BR-021 | Loại câu hỏi | Không có | Thấp | - | - | - | L0 |
| BR-002 | Danh sách vai trò | Không có | Thấp | - | - | - | L0 |
