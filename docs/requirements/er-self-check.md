# Tự kiểm tra ER v1.0.0, 28/12/2026

BLOCKER 0, MAJOR 0, MINOR 2.

| # | Mã | Mức | Vị trí | Bằng chứng | Đề xuất |
|---|---|---|---|---|---|
| 1 | C10 | MINOR | Mọi bảng | Đề tài không nêu lượng dữ liệu | Dùng giả định trong er-model.md, không phân vùng bảng |
| 2 | Q2 | MINOR | attempt_answers.is_correct | Suy ra được từ question_options.is_correct vì đề đã khóa | Giữ, để ghi lại đúng kết quả đã chấm; lưu cùng transaction |

F1 đến F5: đạt. Không có yêu cầu biến động Cao và không có bảng cấu hình L1 trở lên; mỗi lượt làm lưu `pass_score` đã dùng nên đổi quy tắc sau này không đổi kết quả cũ.

## Thử thách thay đổi

Không có kịch bản khả năng Cao hoặc Trung bình.

| Kịch bản | Khả năng | Loại | Phần ER bị ảnh hưởng | Kết luận |
|---|---|---|---|---|
| Đổi mức đạt hoặc số lượt mặc định | Thấp | A | Chỉ giá trị mặc định; bài cũ giữ giá trị đã lưu | Đạt |
| Đổi hồi tố mức đạt của bài đã mở | Thấp | C | attempts, enrollments | Giới hạn đã biết |
| Một khóa có nhiều bài kiểm tra | Thấp | C | Bỏ unique của assessments.course_id; định nghĩa lại hoàn thành khóa | Giới hạn đã biết |
| Câu hỏi nhiều đáp án đúng | Thấp | C | questions, attempt_answers, cách chấm | Giới hạn đã biết |
| Thêm bài học sau khi xuất bản | Thấp | C | course_lessons, tiến độ của người đang học | Giới hạn đã biết |
| Nhiều giảng viên một khóa | Thấp | C | courses.instructor_id thành bảng nối, sự kiện ghi danh | Giới hạn đã biết |
| Thu học phí, duyệt ghi danh | Thấp | B | Thêm trạng thái trước ACTIVE và bảng mới | Chấp nhận |
| Thêm danh mục khóa học | Thấp | B | Thêm bảng categories | Chấp nhận |
| Một người vừa dạy vừa học | Thấp | A | Keycloak cho phép nhiều vai trò; users.role chỉ để tìm kiếm | Chấp nhận |
| Xem lại kết quả đúng như lúc chấm | Thấp | A | attempts lưu điểm và mức đạt | Đạt |
