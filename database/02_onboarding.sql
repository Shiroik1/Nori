-- Store the questionnaire, course selection and optional exam preferences.
-- Course catalog and enrollment availability.
create table courses(
    id bigint auto_increment primary key,
    code varchar(20) not null unique,
    title varchar(100) not null,
    selectable boolean not null default false
);

-- Questionnaire answers, course preferences and exam targets for each student.
create table student_profiles(
    student_id bigint PRIMARY KEY,

    experience varchar(30),
    kana_knowledge varchar(20),
    learning_goal varchar(30),

    available_minutes int,
    daily_goal_minutes int,

    has_exam_target boolean default false,
    exam_level varchar(10),
    exam_date date,
    revision_weeks int not null default 4,

    recommended_course_id bigint,
    selected_course_id bigint,

    onboarding_mode varchar(20) not null default 'QUESTIONNAIRE',
    onboarding_step int not null default 1,
    onboarding_completed boolean not null default false,

    foreign key (student_id) references accounts(id),
    foreign key (recommended_course_id) references courses(id),
    foreign key (selected_course_id) references courses(id)
);

insert into courses (code, title, selectable)
VALUES
    ('FUNDAMENTALS', 'Japanese Fundamentals', true),
    ('N5', 'JLPT N5', true),
    ('N4', 'JLPT N4', false),
    ('N3', 'JLPT N3', false),
    ('N2', 'JLPT N2', false),
    ('N1', 'JLPT N1', false);
