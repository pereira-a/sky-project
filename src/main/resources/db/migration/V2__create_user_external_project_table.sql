create table tb_user_external_project (
    id          bigint       generated always as identity,
    user_id     bigint       not null,
    external_id varchar(200) not null,
    name        varchar(120) not null,
    constraint pk_tb_user_external_project primary key (id),
    constraint fk_tb_user_external_project_tb_user
        foreign key (user_id) references tb_user (id) on delete cascade,
    constraint uk_tb_user_external_project_user_id_external_id
        unique (user_id, external_id)
);

comment on table tb_user_external_project is 'External Project identifier for users';
comment on column tb_user_external_project.id is 'unique identifier of the external project link';
comment on column tb_user_external_project.user_id is 'unique identifier of the user';
comment on column tb_user_external_project.external_id is 'identifier of external project, supplied by the user';
comment on column tb_user_external_project.name is 'Name of external project';
