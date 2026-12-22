-- Create the database and account table, then assign privileges to the application account.
create database if not exists nori
character set utf8mb4
collate utf8mb4_0900_ai_ci;

use nori;

-- Authentication, account roles and account availability.
create table accounts (
    id bigint auto_increment primary key,
    username varchar(32) character set ascii collate ascii_general_ci not null unique,
    display_name varchar(100) not null,
    password_hash varchar(255) not null,
    role varchar(20) not null default 'STUDENT',
    is_system_admin boolean not null default false,
    active boolean not null default true,
    created_at datetime(6) not null default (UTC_TIMESTAMP(6)),
    check(role in ('STUDENT','STAFF')),
    check(is_system_admin = false or role = 'STAFF')
);

grant select, insert, update on nori.* to 'nori_app'@'localhost';

UPDATE accounts
SET role = 'STAFF',
is_system_admin = TRUE
WHERE id = 2
AND username = 'shirohige4579';
