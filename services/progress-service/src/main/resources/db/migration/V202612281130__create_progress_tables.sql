-- The lessons of every published course, copied from course-service events. The list never changes.
create table course_lessons (
    id          uuid         not null,
    course_id   uuid         not null,
    lesson_id   uuid         not null,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null,
    version     bigint       not null,
    constraint course_lessons_pkey primary key (id),
    constraint course_lessons_course_id_lesson_id_key unique (course_id, lesson_id)
);

create table course_progress (
    id                 uuid         not null,
    enrollment_id      uuid         not null,
    course_id          uuid         not null,
    student_id         uuid         not null,
    instructor_id      uuid         not null,
    enrollment_status  varchar(20)  not null,
    status_version     integer      not null,
    completed_at       timestamptz,
    created_at         timestamptz  not null,
    updated_at         timestamptz  not null,
    version            bigint       not null,
    constraint course_progress_pkey primary key (id),
    constraint course_progress_enrollment_id_key unique (enrollment_id),
    constraint course_progress_enrollment_status_check
        check (enrollment_status in ('ACTIVE', 'CANCELLED', 'COMPLETED'))
);

create index course_progress_course_id_idx on course_progress (course_id);
create index course_progress_student_id_idx on course_progress (student_id);
create index course_progress_instructor_id_idx on course_progress (instructor_id);

create table lesson_completions (
    id                  uuid         not null,
    course_progress_id  uuid         not null,
    lesson_id           uuid         not null,
    completed_at        timestamptz  not null,
    created_at          timestamptz  not null,
    updated_at          timestamptz  not null,
    version             bigint       not null,
    constraint lesson_completions_pkey primary key (id),
    constraint lesson_completions_course_progress_id_fkey
        foreign key (course_progress_id) references course_progress (id),
    constraint lesson_completions_course_progress_id_lesson_id_key
        unique (course_progress_id, lesson_id)
);

create table outbox_events (
    id            uuid          not null,
    topic         varchar(200)  not null,
    message_key   varchar(100)  not null,
    payload       jsonb         not null,
    published_at  timestamptz,
    created_at    timestamptz   not null,
    updated_at    timestamptz   not null,
    version       bigint        not null,
    constraint outbox_events_pkey primary key (id)
);

create index outbox_events_waiting_idx on outbox_events (id) where published_at is null;

create table processed_messages (
    message_id    uuid         not null,
    processed_at  timestamptz  not null,
    constraint processed_messages_pkey primary key (message_id)
);
