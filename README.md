# Nền tảng học trực tuyến

Backend quản lý khóa học, ghi danh, tiến độ học, bài kiểm tra và thông báo. Gồm 6 microservice Spring Boot sau một API Gateway, kèm CI/CD, giám sát và log tập trung.

[Kiến trúc và luồng nghiệp vụ](docs/architecture.md) · [Kịch bản demo](docs/demo.md) · [Yêu cầu và thiết kế](docs/requirements) · [Quyết định kỹ thuật](docs/adr) · [OpenAPI và schema sự kiện](contracts) · [Postman](postman)

## Chạy trên Linux

Cần Docker Engine 25 và Compose 2.24 trở lên, và RAM trống khoảng 8 GB (hoặc 5 GB nếu bỏ phần log). Không cần cài Java.

```bash
deploy/scripts/init-env.sh                 # tạo .env với mật khẩu ngẫu nhiên
docker compose build                       # lần đầu mất vài phút
docker compose up -d --wait
deploy/scripts/smoke-test.sh               # mọi dòng phải là "ok"
deploy/scripts/demo-flow.sh                # chạy thử cả luồng, cần jq
```

Máy ít RAM: xóa `:compose.logging.yaml` khỏi `COMPOSE_FILE` trong `.env`. Elasticsearch và Kibana dùng nhiều bộ nhớ nhất.

| Địa chỉ | Là gì | Đăng nhập |
|---|---|---|
| http://localhost:8080/api/v1 | API qua gateway | Token của Keycloak |
| http://localhost:8180 | Keycloak | `KEYCLOAK_ADMIN_USERNAME`, `KEYCLOAK_ADMIN_PASSWORD` |
| http://localhost:3001 | Grafana | `admin`, `GRAFANA_ADMIN_PASSWORD` |
| http://localhost:9090, http://localhost:9093 | Prometheus, Alertmanager | Không |
| http://localhost:5601 | Kibana | Không |

Mật khẩu nằm trong `.env`. Tài khoản demo dùng chung `DEMO_USER_PASSWORD`, tên đăng nhập là email: `admin1@learning.example` (quản trị), `instructor1@` và `instructor2@` (giảng viên), `student1@` và `student2@` (học viên).

Mọi cổng chỉ mở trên chính máy đó. Muốn mở ra ngoài, đặt một reverse proxy có TLS phía trước gateway và Keycloak, và sửa `KEYCLOAK_PUBLIC_URL`. Prometheus, Alertmanager và Kibana không có đăng nhập nên đừng mở; dùng SSH tunnel: `ssh -L 5601:localhost:5601 user@server`.

## Phát triển một service

Cần JDK 25 và Docker (test tự chạy PostgreSQL và Kafka bằng Testcontainers).

```bash
cd services/course-service
./gradlew check            # test, định dạng, luật kiến trúc, độ phủ
./gradlew spotlessApply    # tự định dạng code
```

Chạy service ngoài Docker, ví dụ course-service:

```bash
docker compose -f compose.yaml -f compose.dev.yaml up -d --wait course-db kafka keycloak
export DB_URL=jdbc:postgresql://localhost:5432/course
export DB_PASSWORD="$(sed -n 's/^COURSE_DB_PASSWORD=//p' .env)"
cd services/course-service && SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

Cổng khi chạy ngoài Docker: gateway 8080, user 8101, course 8102, enrollment 8103, progress 8104, assessment 8105, notification 8106. Cổng database trên máy nằm trong `compose.dev.yaml`. user-service, enrollment-service và assessment-service cần thêm `SERVICE_CLIENT_SECRET`, lấy từ `USER_CLIENT_SECRET`, `ENROLLMENT_CLIENT_SECRET` và `ASSESSMENT_CLIENT_SECRET`. Mô tả OpenAPI của service đang chạy ở `/v3/api-docs`, tắt ở môi trường prod.

Trước khi viết code, đọc [AGENTS.md](AGENTS.md). Đổi dữ liệu thì theo [ER-AGENT.md](ER-AGENT.md), đổi API thì theo [API-AGENT.md](API-AGENT.md) và sửa `contracts/` trước; `ContractIT` sẽ báo lỗi nếu code khác hợp đồng.

## Quy tắc nghiệp vụ

- Học viên tự đăng ký ở Keycloak. Quản trị tạo tài khoản giảng viên, khóa và mở tài khoản.
- Giảng viên chỉ quản lý khóa của mình. Khóa đi từ nháp, đã xuất bản tới lưu trữ. Khóa đã xuất bản không thêm hoặc xóa chương và bài học.
- Ghi danh miễn phí. Hủy rồi ghi danh lại thì học tiếp tiến độ cũ.
- Chỉ học viên của khóa mới xem được nội dung bài học và đề kiểm tra. Người khác chỉ thấy mục lục.
- Mỗi khóa một bài trắc nghiệm, mặc định đạt từ 70 điểm và tối đa 3 lượt.
- Hoàn thành khóa khi học hết bài và đạt bài kiểm tra.

Danh sách đầy đủ: [business-requirements.md](docs/requirements/business-requirements.md).

## CI/CD

| Workflow | Chạy khi | Việc |
|---|---|---|
| `ci.yml` | Mỗi pull request | Test, định dạng, kiến trúc, độ phủ, quét secret, kiểm tra hợp đồng và cảnh báo, build và quét image. Báo cáo test được giữ lại |
| `delivery.yml` | Merge vào `main` | Như trên, đẩy image tag SHA lên GHCR, deploy staging, smoke test |
| `release.yml` | Tag `v*.*.*` | Deploy production sau khi có người duyệt, dùng lại image đã qua staging |
| `rollback.yml` | Bấm tay | Chạy lại một SHA cũ |

Pipeline chặn lỗ hổng HIGH và CRITICAL đã có bản vá. Deploy hỏng hoặc smoke test không đạt thì `deploy.sh` tự quay về bản trước. Migration phải chạy được với cả bản ứng dụng ngay trước đó, vì rollback không quay lùi database.

### Cài đặt một lần

1. Trên GitHub, bật branch protection cho `main`: bắt buộc pull request và check `CI passed`.
2. Tạo environment `staging` và `production`. Với `production`, thêm *Required reviewers*.
3. Ở mỗi environment, thêm secret `DEPLOY_HOST`, `DEPLOY_USER`, `DEPLOY_SSH_KEY`, và `DEPLOY_KNOWN_HOSTS` (kết quả của `ssh-keyscan <host>`, đã đối chiếu với server).
4. Trên server: cài Docker, tạo thư mục `/opt/online-learning` thuộc về user deploy (đổi được bằng biến `DEPLOY_PATH`). Chép `.env.example` và `deploy/scripts/init-env.sh` vào đúng chỗ rồi chạy `init-env.sh`.
5. Tạo repository variable `DEPLOY_ENABLED` bằng `true`. Trước đó, `delivery.yml` chỉ build và đẩy image.

## Cảnh báo

`ServiceDown`, `HighErrorRate` (trên 5% lỗi 5xx), `HighLatency` (p95 trên 1 giây), `DeadLetters` (sự kiện không xử lý được), `OutboxStuck` (sự kiện chưa gửi được lên Kafka). Cảnh báo hiện ở Alertmanager và Grafana. Muốn nhận qua email hoặc chat, thêm receiver vào `deploy/alertmanager/alertmanager.yml`.

## Giới hạn đã biết

- Mỗi thành phần chạy một bản trên một máy, nên máy hỏng thì cả hệ thống ngừng, và mỗi lần deploy có một khoảng ngừng ngắn. Chưa có sao lưu database tự động.
- Tiến độ, quyền xem bài và trạng thái hoàn thành được cập nhật qua Kafka, nên có hiệu lực sau khoảng một giây.
- Client `learning-postman` cho đăng nhập bằng mật khẩu để demo và smoke test. Có học viên thật thì phải tắt client này, xóa tài khoản demo và đổi cách smoke test đăng nhập.
- Realm Keycloak chỉ được nạp lần đầu. Sửa `learning-realm.json` sau đó không có tác dụng; phải sửa trong giao diện quản trị.
