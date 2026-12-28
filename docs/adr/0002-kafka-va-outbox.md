# ADR 0002: Chỉ dùng Kafka, gửi sự kiện qua outbox

Ngày 28/12/2026. Trạng thái: chủ dự án đã duyệt trong `plan.md`.

- Chọn Kafka vì giữ được thứ tự sự kiện của cùng một ghi danh và cho phép nhiều service đọc cùng một sự kiện. Chưa có việc nào cần RabbitMQ.
- Service ghi sự kiện vào `outbox_events` trong cùng transaction với dữ liệu, rồi job gửi lên Kafka. Kafka ngừng thì ghi danh, học và nộp bài vẫn chạy, sự kiện được gửi sau.
- Kafka có thể giao một sự kiện nhiều lần. Service nhận ghi `messageId` vào `processed_messages` nên chỉ xử lý một lần.
- Sự kiện xử lý lỗi sau các lần thử lại được chuyển sang topic `<topic>.<service>.dlt` và phát cảnh báo `DeadLetters`.
