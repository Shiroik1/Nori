set @fundamentals_id = (
select id
from courses
where code = 'FUNDAMENTALS'
);

set @n5_id = (
select id
from courses
where code = 'N5'
);

insert into lessons (
course_id,
lesson_number,
title
)
VALUES (@fundamentals_id, 1, 'Hiragana'),
(@fundamentals_id, 2, 'Katakana'),
(@fundamentals_id, 3, 'Special Sounds');

insert into lessons (
course_id,
lesson_number,
title
)
VALUES (@n5_id , 4, 'Lesson 04'),
(@n5_id , 5, 'Lesson 05'),
(@n5_id , 6, 'Lesson 06'),
(@n5_id , 7, 'Lesson 07'),
(@n5_id , 8, 'Lesson 08'),
(@n5_id , 9, 'Lesson 09'),
(@n5_id , 10, 'Lesson 10'),
(@n5_id , 11, 'Lesson 11'),
(@n5_id , 12, 'Lesson 12'),
(@n5_id , 13, 'Lesson 13'),
(@n5_id , 14, 'Lesson 14'),
(@n5_id , 15, 'Lesson 15'),
(@n5_id , 16, 'Lesson 16'),
(@n5_id , 17, 'Lesson 17'),
(@n5_id , 18, 'Lesson 18'),
(@n5_id , 19, 'Lesson 19'),
(@n5_id , 20, 'Lesson 20'),
(@n5_id , 21, 'Lesson 21'),
(@n5_id , 22, 'Lesson 22'),
(@n5_id , 23, 'Lesson 23'),
(@n5_id , 24, 'Lesson 24'),
(@n5_id , 25, 'Lesson 25');

set @hiragana_id = (
select id
from lessons
where course_id  = @fundamentals_id
and lesson_number = 1
);

insert into sections(
lesson_id,
section_type,
title,
sort_order
)
values(
@hiragana_id,
'KANA',
'Basic Vowel Sounds',
1
);

set @vowel_section_id = (
select id
from sections
where lesson_id = @hiragana_id
and sort_order = 1
);

insert into activities(
section_id,
activity_type,
title,
estimated_minutes,
sort_order
)
VALUES (
@vowel_section_id,
'STUDY',
'Learn the five vowel characters',
10,
1
),
(
@vowel_section_id ,
'PRACTICE',
'Practice vowel recognition',
5,
2
);

select
c.title as course,
l.title as lesson,
s.title as section,
a.title as activity,
a.estimated_minutes
from courses c
join lessons l on l.course_id = c.id 
join sections s on s.lesson_id = l.id
join activities a on a.section_id = s.id
order by
l.lesson_number,
s.sort_order,
a.sort_order;
