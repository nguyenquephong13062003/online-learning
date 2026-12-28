-- Search ignores Vietnamese accents. unaccent is a trusted extension, so no superuser is needed.
create extension if not exists unaccent;

create table users (
    id                uuid          not null,
    keycloak_user_id  uuid          not null,
    email             varchar(254)  not null,
    full_name         varchar(200)  not null,
    role              varchar(20)   not null,
    status            varchar(20)   not null,
    created_at        timestamptz   not null,
    updated_at        timestamptz   not null,
    version           bigint        not null,
    constraint users_pkey primary key (id),
    constraint users_keycloak_user_id_key unique (keycloak_user_id),
    constraint users_email_key unique (email),
    constraint users_role_check check (role in ('ADMIN', 'INSTRUCTOR', 'STUDENT')),
    constraint users_status_check check (status in ('ACTIVE', 'DISABLED'))
);

create index users_role_status_idx on users (role, status);
