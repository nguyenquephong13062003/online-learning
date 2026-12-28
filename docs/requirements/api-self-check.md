# Tự kiểm tra API v1.0.0, 28/12/2026, theo ER v1.0.0

BLOCKER 0, MAJOR 0, MINOR 1. Endpoint: 39 | Use case: 8 | Vai trò: 3 và SERVICE.

Đã kiểm tra bằng máy: 6 file OpenAPI 3.1 hợp lệ; mọi ví dụ request, response và 4 sự kiện khớp schema; danh mục, quyền và `errorCode` trong `api-requirements.md` được sinh từ cùng nguồn với OpenAPI.

| # | Mã | Mức | Vị trí | Bằng chứng | Đề xuất |
|---|---|---|---|---|---|
| 1 | AC1 | MINOR | BR-003, BR-026 | Không có endpoint thực hiện trực tiếp, chỉ xem được kết quả | Đúng chủ ý: đăng ký ở Keycloak, hoàn thành khóa do sự kiện |

AF1, AF2: không áp dụng, vì không có yêu cầu biến động Cao. AF3: phiên bản đầu tiên.

## Thay đổi

| Kịch bản | Khả năng | Loại | Kết luận |
|---|---|---|---|
| Đổi điều kiện hủy ghi danh | Thấp | A | Vẫn trả 409 |
| Thêm vai trò trợ giảng | Thấp | B | Thêm quyền |
| Thêm trạng thái ghi danh | Thấp | B | `status` ghi rõ client phải xử lý giá trị chưa biết |
| Cho học viên xem đáp án sau khi hết lượt | Thấp | B | Field `correct` đã có trong schema |
| Nhiều bài kiểm tra một khóa | Thấp | B | Danh sách đã lọc theo `courseId`; chỉ đổi quy tắc |
| Thêm client mobile | Thấp | A | Không cần đổi hợp đồng |

## Lạm dụng

| Tình huống | Hệ thống phản ứng |
|---|---|
| Đổi `id` sang bản ghi của người khác | 404, vì phạm vi OWN lọc trong câu truy vấn |
| Gửi thêm `role`, `status`, `instructorId`, `studentId`, `score` | Request không có các field này; giá trị lấy từ token hoặc server tự tính |
| Học viên xem đáp án | Field `correct` không được trả cho STUDENT; có test riêng |
| Vào học khi chưa ghi danh hoặc đã hủy | 404 với bài học và đề kiểm tra |
| Bấm hoàn thành bài nhiều lần, hai bài cuối cùng lúc | Tiến độ không tăng thêm; chỉ phát một sự kiện |
| Nộp bài hai lần do mất mạng | Cùng `Idempotency-Key` trả lại kết quả cũ |
| Nộp song song để vượt số lượt | Khóa dòng theo học viên và unique theo số lượt |
| Hai người cùng sửa | 409 VERSION_CONFLICT |
| Lọc theo `studentId` của người khác | Danh sách rỗng, vì phạm vi luôn được áp trước bộ lọc |
| Dò mật khẩu, đăng ký hàng loạt | Bật chống dò mật khẩu của Keycloak; gateway giới hạn tần suất API |
| Token của tài khoản vừa bị khóa | Còn dùng tối đa 15 phút, ghi trong đặc tả API-005 |
