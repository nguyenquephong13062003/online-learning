-- Search ignores Vietnamese accents. unaccent is a trusted extension, so no superuser is needed.
create extension if not exists unaccent;

create table courses (
    id               uuid          not null,
    instructor_id    uuid          not null,
    instructor_name  varchar(200)  not null,
    title            varchar(200)  not null,
    description      varchar(5000),
    status           varchar(20)   not null,
    published_at     timestamptz,
    archived_at      timestamptz,
    created_at       timestamptz   not null,
    updated_at       timestamptz   not null,
    version          bigint        not null,
    constraint courses_pkey primary key (id),
    constraint courses_status_check check (status in ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    constraint courses_published_at_check check ((status = 'DRAFT') = (published_at is null)),
    constraint courses_archived_at_check check ((status = 'ARCHIVED') = (archived_at is not null))
);

create index courses_instructor_id_idx on courses (instructor_id);
create index courses_status_published_at_idx on courses (status, published_at);

create table chapters (
    id          uuid          not null,
    course_id   uuid          not null,
    title       varchar(200)  not null,
    sort_order  integer       not null,
    created_at  timestamptz   not null,
    updated_at  timestamptz   not null,
    version     bigint        not null,
    constraint chapters_pkey primary key (id),
    constraint chapters_course_id_fkey foreign key (course_id) references courses (id),
    constraint chapters_sort_order_check check (sort_order > 0)
);

create index chapters_course_id_idx on chapters (course_id);

create table lessons (
    id          uuid          not null,
    chapter_id  uuid          not null,
    title       varchar(200)  not null,
    content     text,
    video_url   varchar(500),
    sort_order  integer       not null,
    created_at  timestamptz   not null,
    updated_at  timestamptz   not null,
    version     bigint        not null,
    constraint lessons_pkey primary key (id),
    constraint lessons_chapter_id_fkey foreign key (chapter_id) references chapters (id),
    constraint lessons_sort_order_check check (sort_order > 0),
    constraint lessons_content_check check (content is not null or video_url is not null)
);

create index lessons_chapter_id_idx on lessons (chapter_id);

-- A copy kept up to date by enrollment-service events; it decides who may open a lesson.
create table enrollment_snapshots (
    id              uuid         not null,
    enrollment_id   uuid         not null,
    course_id       uuid         not null,
    student_id      uuid         not null,
    status          varchar(20)  not null,
    status_version  integer      not null,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null,
    version         bigint       not null,
    constraint enrollment_snapshots_pkey primary key (id),
    constraint enrollment_snapshots_enrollment_id_key unique (enrollment_id),
    constraint enrollment_snapshots_course_id_student_id_key unique (course_id, student_id),
    constraint enrollment_snapshots_course_id_fkey foreign key (course_id) references courses (id),
    constraint enrollment_snapshots_status_check
        check (status in ('ACTIVE', 'CANCELLED', 'COMPLETED'))
);

create index enrollment_snapshots_student_id_idx on enrollment_snapshots (student_id);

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
