create table assessments (
    id             uuid          not null,
    course_id      uuid          not null,
    instructor_id  uuid          not null,
    title          varchar(200)  not null,
    pass_score     integer       not null,
    max_attempts   integer       not null,
    status         varchar(20)   not null,
    published_at   timestamptz,
    created_at     timestamptz   not null,
    updated_at     timestamptz   not null,
    version        bigint        not null,
    constraint assessments_pkey primary key (id),
    constraint assessments_course_id_key unique (course_id),
    constraint assessments_pass_score_check check (pass_score between 1 and 100),
    constraint assessments_max_attempts_check check (max_attempts between 1 and 10),
    constraint assessments_status_check check (status in ('DRAFT', 'PUBLISHED')),
    constraint assessments_published_at_check
        check ((status = 'PUBLISHED') = (published_at is not null))
);

create index assessments_instructor_id_idx on assessments (instructor_id);

create table questions (
    id             uuid           not null,
    assessment_id  uuid           not null,
    content        varchar(2000)  not null,
    sort_order     integer        not null,
    created_at     timestamptz    not null,
    updated_at     timestamptz    not null,
    version        bigint         not null,
    constraint questions_pkey primary key (id),
    constraint questions_assessment_id_fkey foreign key (assessment_id) references assessments (id),
    constraint questions_sort_order_check check (sort_order > 0)
);

create index questions_assessment_id_idx on questions (assessment_id);

create table question_options (
    id           uuid           not null,
    question_id  uuid           not null,
    content      varchar(1000)  not null,
    is_correct   boolean        not null,
    sort_order   integer        not null,
    created_at   timestamptz    not null,
    updated_at   timestamptz    not null,
    version      bigint         not null,
    constraint question_options_pkey primary key (id),
    constraint question_options_question_id_fkey
        foreign key (question_id) references questions (id) on delete cascade
);

create index question_options_question_id_idx on question_options (question_id);

-- A question never has two correct options.
create unique index question_options_correct_key on question_options (question_id) where is_correct;

-- A copy kept up to date by enrollment-service events; it decides who may take an assessment.
create table enrollment_snapshots (
    id              uuid          not null,
    enrollment_id   uuid          not null,
    course_id       uuid          not null,
    course_title    varchar(200)  not null,
    student_id      uuid          not null,
    student_name    varchar(200)  not null,
    status          varchar(20)   not null,
    status_version  integer       not null,
    created_at      timestamptz   not null,
    updated_at      timestamptz   not null,
    version         bigint        not null,
    constraint enrollment_snapshots_pkey primary key (id),
    constraint enrollment_snapshots_enrollment_id_key unique (enrollment_id),
    constraint enrollment_snapshots_course_id_student_id_key unique (course_id, student_id),
    constraint enrollment_snapshots_status_check
        check (status in ('ACTIVE', 'CANCELLED', 'COMPLETED'))
);

create index enrollment_snapshots_student_id_idx on enrollment_snapshots (student_id);

create table attempts (
    id               uuid           not null,
    assessment_id    uuid           not null,
    enrollment_id    uuid           not null,
    student_id       uuid           not null,
    student_name     varchar(200)   not null,
    attempt_number   integer        not null,
    correct_count    integer        not null,
    total_questions  integer        not null,
    score            numeric(5, 2)  not null,
    pass_score       integer        not null,
    passed           boolean        not null,
    submitted_at     timestamptz    not null,
    idempotency_key  varchar(100)   not null,
    request_hash     varchar(64)    not null,
    created_at       timestamptz    not null,
    updated_at       timestamptz    not null,
    version          bigint         not null,
    constraint attempts_pkey primary key (id),
    constraint attempts_assessment_id_fkey foreign key (assessment_id) references assessments (id),
    constraint attempts_assessment_id_student_id_attempt_number_key
        unique (assessment_id, student_id, attempt_number),
    constraint attempts_student_id_idempotency_key_key unique (student_id, idempotency_key),
    constraint attempts_attempt_number_check check (attempt_number > 0),
    constraint attempts_correct_count_check
        check (total_questions > 0 and correct_count between 0 and total_questions),
    constraint attempts_score_check check (score between 0 and 100),
    constraint attempts_passed_check
        check (passed = (correct_count * 100 >= pass_score * total_questions))
);

create index attempts_submitted_at_idx on attempts (submitted_at);

create table attempt_answers (
    id                  uuid         not null,
    attempt_id          uuid         not null,
    question_id         uuid         not null,
    question_option_id  uuid         not null,
    is_correct          boolean      not null,
    created_at          timestamptz  not null,
    updated_at          timestamptz  not null,
    version             bigint       not null,
    constraint attempt_answers_pkey primary key (id),
    constraint attempt_answers_attempt_id_fkey foreign key (attempt_id) references attempts (id),
    constraint attempt_answers_question_id_fkey foreign key (question_id) references questions (id),
    constraint attempt_answers_question_option_id_fkey
        foreign key (question_option_id) references question_options (id),
    constraint attempt_answers_attempt_id_question_id_key unique (attempt_id, question_id)
);

create index attempt_answers_question_id_idx on attempt_answers (question_id);
create index attempt_answers_question_option_id_idx on attempt_answers (question_option_id);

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
