create table notifications (
    id            uuid          not null,
    user_id       uuid          not null,
    type          varchar(20)   not null,
    course_id     uuid          not null,
    course_title  varchar(200)  not null,
    score         numeric(5, 2),
    passed        boolean,
    read_at       timestamptz,
    created_at    timestamptz   not null,
    updated_at    timestamptz   not null,
    version       bigint        not null,
    constraint notifications_pkey primary key (id),
    constraint notifications_type_check
        check (type in ('ENROLLED', 'CANCELLED', 'COMPLETED', 'ASSESSMENT_GRADED')),
    constraint notifications_score_check
        check ((type = 'ASSESSMENT_GRADED') = (score is not null)),
    constraint notifications_passed_check
        check ((type = 'ASSESSMENT_GRADED') = (passed is not null))
);

create index notifications_user_id_created_at_idx on notifications (user_id, created_at);

create table processed_messages (
    message_id    uuid         not null,
    processed_at  timestamptz  not null,
    constraint processed_messages_pkey primary key (message_id)
);
