# Kết quả quét bảo mật

Quét ngày 28/12/2026 bằng Trivy 0.77.0, cùng phiên bản với pipeline.

| Image | CRITICAL | HIGH | MEDIUM | LOW |
|---|---:|---:|---:|---:|
| gateway | 0 | 0 | 50 | 5 |
| user-service | 0 | 0 | 50 | 5 |
| course-service | 0 | 0 | 50 | 5 |
| enrollment-service | 0 | 0 | 50 | 5 |
| progress-service | 0 | 0 | 50 | 5 |
| assessment-service | 0 | 0 | 50 | 5 |
| notification-service | 0 | 0 | 50 | 5 |

Pipeline chặn khi có lỗ hổng HIGH hoặc CRITICAL đã có bản vá. Báo cáo đầy đủ của từng image nằm trong artifact `trivy-<image>` của mỗi lần chạy CI.

Secret: job "Secrets, contracts and configuration" chạy Gitleaks trên toàn bộ lịch sử commit và không phát hiện secret nào.
