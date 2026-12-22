-- Define the course, lesson, section and activity hierarchy.
-- Ordered lesson slots and publication state within a course.
create table lessons (
    id bigint auto_increment primary key,
    course_id bigint not null,
    lesson_number int not null,
    title varchar(150) not null,
    description text,
    published boolean not null default false,
    foreign key (course_id) references courses(id),
    unique (course_id, lesson_number),
    check(lesson_number > 0)
);

-- Required or optional study sections within each lesson.
create table sections (
    id bigint auto_increment primary key,
    lesson_id bigint not null,
    section_type varchar(30) not null,
    title varchar(150) not null,
    sort_order int not null,
    is_required boolean not null default true,
    foreign key(lesson_id) references lessons(id),
    unique(lesson_id,sort_order),
    check(sort_order > 0),
    check(section_type in (
            'KANA',
            'VOCABULARY',
            'KANJI',
            'GRAMMER',
            'GRAMMAR',
            'READING',
            'LISTENING',
            'ASSESSMENT'
        ))
);

-- Ordered study and practice activities within each section.
create table activities(
    id bigint auto_increment primary key,
    section_id bigint not null,
    activity_type varchar(30) not null,
    title varchar(150) not null,
    description text,
    estimated_minutes int not null,
    sort_order int not null,
    is_required boolean not null default true,
    foreign key (section_id) references sections(id),
    unique (section_id, sort_order),
    check(estimated_minutes > 0),
    check(sort_order > 0),
    check(activity_type in (
            'STUDY',
            'PRACTICE',
            'ASSESSMENT'
        ))
);
