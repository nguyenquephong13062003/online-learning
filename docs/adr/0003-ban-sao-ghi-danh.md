# ADR 0003: Giữ bản sao ghi danh ở course-service và assessment-service

Ngày 28/12/2026. Trạng thái: chủ dự án đã duyệt trong `er-model.md`.

Nội dung bài học và đề kiểm tra chỉ dành cho học viên của khóa. Hai cách để biết ai đang học: hỏi enrollment-service ở mỗi lần xem, hoặc giữ một bản sao cập nhật qua sự kiện.

Quyết định: giữ bản sao `enrollment_snapshots`. enrollment-service ngừng thì học viên vẫn đọc bài và nộp bài được, và không có thêm một lời gọi HTTP cho mỗi lần xem.

Hệ quả: quyền xem có hiệu lực sau khi ghi danh khoảng một giây. Sự kiện mang `statusVersion`, sự kiện cũ tới muộn bị bỏ qua.
