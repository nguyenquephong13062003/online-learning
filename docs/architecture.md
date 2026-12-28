# Kiến trúc

## Các thành phần

```mermaid
flowchart LR
    client([Trình duyệt, Postman]) -->|đăng nhập| kc[Keycloak]
    client -->|token| gw[Gateway<br/>kiểm tra token, giới hạn tần suất]
    gw --- redis[(Redis)]
    gw --> usr[user-service] --> usrdb[(user)]
    gw --> crs[course-service] --> crsdb[(course)]
    gw --> enr[enrollment-service] --> enrdb[(enrollment)]
    gw --> prg[progress-service] --> prgdb[(progress)]
    gw --> asm[assessment-service] --> asmdb[(assessment)]
    gw --> noti[notification-service] --> notidb[(notification)]
    usr -->|HTTP: tạo, khóa tài khoản| kc
    enr -->|HTTP: khóa còn mở?| crs
    asm -->|HTTP: khóa của giảng viên này?| crs
```

| Service | Việc | Dữ liệu |
|---|---|---|
| gateway | Cửa vào duy nhất. Không chứa nghiệp vụ | Bộ đếm trong Redis |
| user-service | Hồ sơ, tài khoản giảng viên, khóa và mở tài khoản | users |
| course-service | Khóa học, chương, bài học | courses, chapters, lessons |
| enrollment-service | Ghi danh, hủy, hoàn thành khóa | enrollments |
| progress-service | Tiến độ học | course_progress, lesson_completions, course_lessons |
| assessment-service | Bài kiểm tra, câu hỏi, lượt làm, chấm điểm | assessments, questions, question_options, attempts, attempt_answers |
| notification-service | Thông báo trong ứng dụng | notifications |

Mỗi service có một PostgreSQL riêng. Không service nào đọc database của service khác. course-service và assessment-service giữ một bản sao nhỏ `enrollment_snapshots` để biết ai đang học khóa nào mà không phải hỏi enrollment-service. Cả gateway và từng service đều kiểm tra token; quyền theo vai trò và theo chủ sở hữu được kiểm tra ở lớp Service.

## Sự kiện

```mermaid
flowchart LR
    crs[course-service] ==>|course.course.published.v1| prg[progress-service]
    enr[enrollment-service] ==>|enrollment.enrollment.status-changed.v1| crs2[course-service]
    enr ==>|status-changed| prg
    enr ==>|status-changed| asm[assessment-service]
    enr ==>|status-changed| noti[notification-service]
    prg ==>|progress.course-progress.completed.v1| enr2[enrollment-service]
    asm ==>|assessment.attempt.graded.v1| enr2
    asm ==>|attempt.graded| noti
```

Service gửi ghi sự kiện vào `outbox_events` cùng transaction với dữ liệu, rồi một job gửi lên Kafka. Service nhận ghi `messageId` vào `processed_messages`, nên nhận trùng cũng chỉ xử lý một lần. Lỗi sau các lần thử lại thì sự kiện vào topic `<topic>.<service>.dlt` và phát cảnh báo `DeadLetters`.

## Ghi danh và học

```mermaid
sequenceDiagram
    actor S as Học viên
    participant E as enrollment
    participant C as course
    participant K as Kafka
    participant P as progress
    S->>E: POST /enrollments
    E->>C: Khóa đã xuất bản?
    alt Khóa đang mở
        E->>E: ACTIVE và ghi outbox, cùng transaction
        E-->>S: 201
        E->>K: status-changed
        K->>P: Tạo tiến độ 0%
        K->>C: Cho xem nội dung bài học
    else Khóa nháp hoặc đã lưu trữ
        E-->>S: 422
    end
    S->>P: POST /course-progress/{id}/complete-lesson
    P->>P: Khóa dòng tiến độ, mỗi bài chỉ tính một lần
    P-->>S: 200, phần trăm mới
    P->>K: Học hết bài thì gửi course-progress.completed
```

## Làm bài và hoàn thành khóa

```mermaid
sequenceDiagram
    actor S as Học viên
    participant A as assessment
    participant K as Kafka
    participant E as enrollment
    participant N as notification
    S->>A: POST /assessments/{id}/attempts (Idempotency-Key)
    alt Key đã dùng với cùng nội dung
        A-->>S: Trả lại kết quả cũ, không mất lượt
    else Lượt mới
        A->>A: Chấm, lưu lượt làm và ghi outbox, cùng transaction
        A-->>S: 201, điểm
        A->>K: attempt.graded
        K->>N: Thông báo có điểm
        K->>E: Đạt thì ghi nhận
        E->>E: Đã học hết bài và đã đạt: COMPLETED
        E->>K: status-changed
        K->>N: Thông báo hoàn thành khóa
    end
```

Hai sự kiện "học hết bài" và "đã đạt" có thể tới theo thứ tự bất kỳ. enrollment-service ghi nhận từng phần, đủ cả hai mới chuyển sang `COMPLETED`.

## Khi một phần bị lỗi

| Tình huống | Hệ thống xử lý |
|---|---|
| Một service ngừng | Gateway trả 503 cho API của service đó, các API khác vẫn chạy |
| Service được gọi trả lời chậm | Chờ kết nối 1 giây, chờ trả lời 3 giây, thử tối đa 3 lần có giãn cách, rồi ngắt mạch |
| Kafka ngừng | Ghi danh, học, nộp bài vẫn lưu được; sự kiện nằm trong outbox và gửi sau |
| Gửi lặp yêu cầu | `Idempotency-Key`, ràng buộc unique và khóa dòng trong database |
| Quá nhiều yêu cầu từ một người dùng | Gateway trả 429 |

## Giám sát và log

```mermaid
flowchart LR
    app[7 ứng dụng] -->|số liệu| prom[Prometheus] --> graf[Grafana]
    prom --> am[Alertmanager]
    app -->|log JSON| docker[File log của Docker] --> fb[Fluent Bit] --> es[(Elasticsearch)] --> kib[Kibana]
```

Gateway gắn `X-Correlation-Id` cho mỗi yêu cầu. Giá trị này đi theo lời gọi HTTP và cả sự kiện Kafka, nên một lần tìm trong Kibana thấy toàn bộ đường đi.

## CI/CD

```mermaid
flowchart LR
    pr[Pull request] --> check[Test, định dạng, kiến trúc, độ phủ] --> scan[Build và quét image]
    main[Merge vào main] --> check
    scan -->|chỉ main| push[GHCR, tag là SHA] --> stg[Deploy staging] --> smoke{Smoke test}
    smoke -->|đạt| done([Xong])
    smoke -->|hỏng| back[Tự quay về bản trước]
    tag[Tag v1.2.3] --> ok[Người duyệt bấm Approve] --> prod[Deploy production, đúng image đã qua staging]
```
