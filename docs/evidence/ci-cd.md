# Minh chứng CI/CD

Ngày 28/12/2026.

## Merge vào `main` thì tự build, quét và đẩy image

[Lần chạy Delivery](https://github.com/nguyenquephong13062003/online-learning/actions/runs/52220424278) của commit `032f03856f7d06f8e323847d5dc835642990919e`: test, build, quét và đẩy đều đạt. Bước deploy được bỏ qua vì chưa có server.

Image trên `ghcr.io/nguyenquephong13062003/online-learning/<tên>`, tag là commit SHA ở trên:

| Image | Digest | Dung lượng nén |
|---|---|---:|
| gateway | `sha256:5b28e43c852f...` | 202 MB |
| user-service | `sha256:4b921ab2f80e...` | 212 MB |
| course-service | `sha256:01e780b46a4b...` | 224 MB |
| enrollment-service | `sha256:efff3dff8702...` | 232 MB |
| progress-service | `sha256:909315868024...` | 224 MB |
| assessment-service | `sha256:ff8d8d41c7a0...` | 233 MB |
| notification-service | `sha256:d8438adb87b7...` | 224 MB |

## Test hỏng thì chặn pipeline

[Pull request 12](https://github.com/nguyenquephong13062003/online-learning/pull/12) cố ý đổi mức đạt mặc định từ 70 thành 60. Kết quả ở [lần chạy CI](https://github.com/nguyenquephong13062003/online-learning/actions/runs/52223351774):

```text
AssessmentControllerIT > create_onlyRequiredFields_usesTheDefaults() FAILED
    java.lang.AssertionError: JSON path "$.data.passScore" expected:<70> but was:<60>
79 tests completed, 1 failed
```

- `Check services/assessment-service` và `CI passed` đỏ, các module khác vẫn được kiểm tra và đạt.
- Không image nào được build.
