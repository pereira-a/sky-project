create table tb_user (
    id            bigint       generated always as identity,
    email         varchar(200) not null,
    username      varchar(50)  not null,
    password_hash varchar(255) not null,
    name          varchar(120),
    version       bigint       not null default 0,
    constraint pk_tb_user primary key (id)
);

create unique index uk_tb_user_email on tb_user (lower(email));
create unique index uk_tb_user_username on tb_user (lower(username));

comment on table tb_user is 'All users';
comment on column tb_user.id is 'unique identifier of the user';
comment on column tb_user.email is 'email for user, unique regardless of case';
comment on column tb_user.username is 'username for user, unique regardless of case';
comment on column tb_user.password_hash is 'hashed password for user';
comment on column tb_user.name is 'name of the user';
comment on column tb_user.version is 'version for optimistic locking';
