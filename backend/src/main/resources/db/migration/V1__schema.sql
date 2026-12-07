create table roles (
    code  varchar(20) primary key,
    title varchar(100) not null
);

create table users (
    id                   uuid primary key,
    username             varchar(64)  not null unique,
    name                 varchar(120) not null,
    password_hash        varchar(100) not null,
    role                 varchar(20)  not null references roles (code),
    active               boolean      not null default true,
    must_change_password boolean      not null default false,
    failed_attempts      integer      not null default 0,
    locked_until         timestamptz,
    created_at           timestamptz  not null,
    updated_at           timestamptz  not null
);

create table refresh_sessions (
    id         uuid primary key,
    user_id    uuid         not null references users (id) on delete cascade,
    token_hash varchar(64)  not null unique,
    created_at timestamptz  not null,
    expires_at timestamptz  not null,
    revoked    boolean      not null default false,
    user_agent varchar(255)
);
create index idx_refresh_sessions_user on refresh_sessions (user_id);

create table data_centers (
    id         uuid primary key,
    name       varchar(120) not null unique,
    location   varchar(200) not null,
    active     boolean      not null default true,
    created_at timestamptz  not null,
    updated_at timestamptz  not null
);

create table tags (
    id   uuid primary key,
    name varchar(40) not null unique
);

create table vps (
    id             uuid primary key,
    external_id    varchar(64)  not null unique,
    name           varchar(120) not null,
    os             varchar(20)  not null,
    status         varchar(20)  not null,
    core_count     integer      not null,
    backup_enabled boolean      not null default false,
    risk           varchar(10)  not null,
    data_center_id uuid         not null references data_centers (id),
    archived       boolean      not null default false,
    version        bigint       not null default 0,
    created_at     timestamptz  not null,
    updated_at     timestamptz  not null,
    constraint chk_vps_os check (os in ('DEBIAN', 'UBUNTU', 'WINDOWS')),
    constraint chk_vps_status check (status in ('RUNNING', 'STOPPED')),
    constraint chk_vps_risk check (risk in ('LOW', 'MEDIUM', 'HIGH')),
    constraint chk_vps_cores check (core_count between 1 and 256)
);
create index idx_vps_name_lower on vps (lower(name));
create index idx_vps_external_id_lower on vps (lower(external_id));
create index idx_vps_data_center on vps (data_center_id);
create index idx_vps_status on vps (status);
create index idx_vps_risk on vps (risk);
create index idx_vps_archived on vps (archived);
create index idx_vps_core_count on vps (core_count);
create index idx_vps_created_at on vps (created_at);

create table vps_tags (
    vps_id uuid not null references vps (id) on delete cascade,
    tag_id uuid not null references tags (id) on delete cascade,
    primary key (vps_id, tag_id)
);
create index idx_vps_tags_tag on vps_tags (tag_id);

create table vps_notes (
    id          uuid primary key,
    vps_id      uuid          not null references vps (id) on delete cascade,
    author_id   uuid references users (id) on delete set null,
    author_name varchar(120)  not null,
    text        varchar(2000) not null,
    pinned      boolean       not null default false,
    created_at  timestamptz   not null,
    updated_at  timestamptz   not null
);
create index idx_vps_notes_vps on vps_notes (vps_id);

create table audit_log (
    id             uuid primary key,
    user_id        uuid,
    username       varchar(64)  not null,
    event_type     varchar(40)  not null,
    entity_type    varchar(40),
    entity_id      varchar(64),
    description    varchar(500),
    correlation_id varchar(64),
    created_at     timestamptz  not null
);
create index idx_audit_created_at on audit_log (created_at);
create index idx_audit_username_lower on audit_log (lower(username));
create index idx_audit_event_type on audit_log (event_type);
create index idx_audit_entity on audit_log (entity_type, entity_id);
