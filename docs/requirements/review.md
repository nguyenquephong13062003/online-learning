# Đánh giá đầu vào, lần 1, 28/12/2026

Kết luận: **PASS**, chủ dự án đã xác nhận các giả định AS-1 đến AS-7 | Chất lượng: 100% (13/13 entity nghiệp vụ) | BLOCKER 0, MAJOR 0, MINOR 2

Người soạn và người đánh giá là cùng một AI, nên đánh giá này không hoàn toàn độc lập.

| # | Mã | Mức | Vị trí | Bằng chứng | Hậu quả nếu bỏ qua | Đề xuất | Quyết định |
|---|---|---|---|---|---|---|---|
| 1 | C10 | MINOR | Mọi bảng | Đề tài không nêu lượng dữ liệu | Có thể thiếu index khi dữ liệu lớn | Dùng giả định trong er-model.md | |
| 2 | Q2 | MINOR | attempt_answers.is_correct | Suy ra được từ phương án đã chọn | Không đáng kể, vì đề đã khóa | Giữ để ghi lại kết quả đã chấm | |

## Phạm vi đã kiểm tra

| Entity | C | M | Q | X |
|---|---|---|---|---|
| users | C10 | đạt | đạt | đạt |
| courses, chapters, lessons | C10 | đạt | đạt | đạt |
| enrollments | C10 | đạt | đạt | đạt |
| course_progress, lesson_completions | C10 | đạt | đạt | đạt |
| assessments, questions, question_options | C10 | đạt | đạt | đạt |
| attempts, attempt_answers | C10 | đạt | Q2 | đạt |
| notifications | C10 | đạt | đạt | đạt |

## Điểm đã xem kỹ

| Mã | Vị trí | Kết quả |
|---|---|---|
| M8 | courses, enrollments, assessments | Mọi trạng thái đều tới được; COMPLETED và ARCHIVED là trạng thái cuối |
| Q2 | course_title, student_name, instructor_id ở service khác; enrollment_snapshots; course_lessons | Có lặp, đã nêu lý do; `status_version` chống sự kiện cũ ghi đè |
| Q3 | attempts.pass_score | Đã chụp lại lúc chấm |
| Q7 | users, enrollments, notifications | Đứng riêng vì service chỉ có một entity |
| Q9 | Ghi danh, tiến độ và kiểm tra | Ba service nối bằng sự kiện; HTTP chỉ một chiều tới course-service, không có vòng |
| X2 | Mọi bảng có phạm vi OWN | Có `student_id`; có `instructor_id` tại chỗ hoặc qua khóa ngoại cùng database |
| X4 | Xuất bản, lưu trữ, ghi danh, hủy, mở bài | Khớp luồng trạng thái |
| X5 | notifications | Có người nhận và `read_at` |
| X7 | API xóa chương, bài, câu hỏi | Chỉ khi còn nháp; khớp RESTRICT và CASCADE |

X3 và X10 không áp dụng vì không có báo cáo và template.

## Chưa kiểm tra được và lý do

- Schema và API chưa chạy thật; sẽ kiểm tra bằng migration và test ở bước 3 đến 5.
