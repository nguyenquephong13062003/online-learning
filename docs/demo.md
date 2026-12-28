# Kịch bản demo

Chuẩn bị: hệ thống đang chạy đủ ba file Compose (xem README). Mục 1 và 2 cần repository GitHub, mục 2 cần thêm server đã cài theo README. Các mục khác chạy ngay trên máy.

| # | Nội dung | Cách làm | Kết quả mong đợi |
|---|---|---|---|
| 1 | Test hỏng thì chặn pipeline | Tạo nhánh, đổi `DEFAULT_PASS_SCORE = 70` thành `60` trong `Assessment.java` của assessment-service, mở pull request | Job `Check services/assessment-service` và `CI passed` đỏ, không build image, không merge được |
| 2 | Deploy tự động | Merge một thay đổi hợp lệ vào `main` | Image mang tag SHA trên GHCR, staging chạy bản mới, smoke test đạt |
| 3 | Luồng nghiệp vụ | `deploy/scripts/demo-flow.sh`, hoặc chạy thư mục *Luồng chính* trong Postman | Tạo khóa, ghi danh, học 100%, trượt lần 1, đạt lần 2, khóa hoàn thành, 4 thông báo |
| 4 | Số liệu | Mở Grafana, dashboard *Learning: overview* rồi *Learning: one service* | Request, độ trễ, tỷ lệ lỗi, CPU, bộ nhớ, JVM |
| 5 | Truy vết | Lấy `correlationId` ở dòng cuối của mục 3, mở Kibana, *Discover*, *Open*, *Learning: application logs*, tìm `correlationId:"demo-..."` | Log của gateway và mọi service tham gia, theo thứ tự thời gian |
| 6 | Tắt một service rồi bật lại | `docker compose stop progress-service`, gọi `/api/v1/course-progress`, chờ hơn 1 phút, rồi `docker compose start progress-service` | API tiến độ trả 503, API khác vẫn chạy, cảnh báo `ServiceDown` ở http://localhost:9093. Bật lại thì cảnh báo tắt |
| 7 | Bản hỏng và rollback | Xem dưới | Hệ thống tự quay về bản cũ |

Muốn thấy sự kiện không bị mất ở mục 6: khi progress-service đang tắt, ghi danh một khóa mới. Bật lại service thì tiến độ của khóa đó tự xuất hiện.

## Mục 7 trên máy cá nhân

```bash
# Gắn tag "good" cho bản đang chạy và tạo bản "bad" có assessment-service không khởi động được
for s in gateway {user,course,enrollment,progress,assessment,notification}-service; do
  docker tag learning/$s:dev learning/$s:good
  docker tag learning/$s:dev learning/$s:bad
done
docker build -t learning/assessment-service:bad - <<'EOF'
FROM learning/assessment-service:dev
ENTRYPOINT ["java", "-jar", "missing.jar"]
EOF

export SKIP_PULL=true                 # image nằm sẵn trên máy
deploy/scripts/deploy.sh good
deploy/scripts/deploy.sh bad          # hỏng, tự quay về good, exit code 1
cat deploy/history.log
```

Trên server, dùng workflow **Rollback** với SHA của bản muốn quay về, hoặc `deploy/scripts/rollback.sh` để về bản ngay trước.

## Bằng chứng đã chạy ngày 28/12/2026

- [Kết quả test](evidence/test-report.md)
- [CI/CD: test hỏng bị chặn, merge thì đẩy image](evidence/ci-cd.md)
- [Kết quả quét image và secret](evidence/security-scan.md)
- [Service ngừng, cảnh báo và khôi phục](evidence/alert.txt)
- [Deploy hỏng và tự rollback](evidence/rollback.txt)
- [Grafana, toàn hệ thống](evidence/grafana-overview.png), [Grafana, một service](evidence/grafana-service.png), [Grafana lúc có cảnh báo](evidence/grafana-alert.png), [Kibana, một Correlation ID](evidence/kibana-correlation-id.png)
