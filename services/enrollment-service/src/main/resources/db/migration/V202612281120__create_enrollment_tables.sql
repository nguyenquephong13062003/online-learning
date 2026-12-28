create table enrollments (
    id                    uuid          not null,
    student_id            uuid          not null,
    student_name          varchar(200)  not null,
    course_id             uuid          not null,
    course_title          varchar(200)  not null,
    instructor_id         uuid          not null,
    status                varchar(20)   not null,
    status_version        integer       not null,
    enrolled_at           timestamptz   not null,
    cancelled_at          timestamptz,
    lessons_completed_at  timestamptz,
    assessment_passed_at  timestamptz,
    completed_at          timestamptz,
    created_at            timestamptz   not null,
    updated_at            timestamptz   not null,
    version               bigint        not null,
    constraint enrollments_pkey primary key (id),
    constraint enrollments_student_id_course_id_key unique (student_id, course_id),
    constraint enrollments_status_check check (status in ('ACTIVE', 'CANCELLED', 'COMPLETED')),
    constraint enrollments_status_version_check check (status_version > 0),
    constraint enrollments_cancelled_at_check
        check ((status = 'CANCELLED') = (cancelled_at is not null)),
    constraint enrollments_completed_at_check check (
        (status = 'COMPLETED') = (completed_at is not null)
        and (status <> 'COMPLETED'
            or (lessons_completed_at is not null and assessment_passed_at is not null))
    )
);

create index enrollments_course_id_idx on enrollments (course_id);
create index enrollments_instructor_id_idx on enrollments (instructor_id);
create index enrollments_status_enrolled_at_idx on enrollments (status, enrolled_at);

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
