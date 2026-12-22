-- Seed the available curriculum slots and initial learning material.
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

set @vowel_study_id = (
    select id
    from activities
    where section_id = @vowel_section_id
    and activity_type  = 'STUDY'
    and sort_order = 1
);

set @vowel_practice_id = (
    select id
    from activities
    where section_id  = @vowel_section_id
    and activity_type  = 'PRACTICE'
    and sort_order  = 2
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

insert into cards (
    activity_id,
    title,
    estimated_minutes,
    sort_order
)
    values(@vowel_study_id, 'Hiragana あ', 1.00, 1);

set @learning_card_id = LAST_INSERT_ID();

insert into cards (
    activity_id,
    title,
    estimated_minutes,
    sort_order
)
    values(@vowel_practice_id , 'Recognize あ', 0.50, 1);

set @practice_card_id = LAST_INSERT_ID();

insert into kana_content(
    card_id,
    character_text,
    reading,
    example_word,
    example_meaning
)
    values(@learning_card_id , 'あ', 'a', 'あめ','Rain');

insert into practice_questions(
    card_id,
    target_learning_card_id,
    question_text,
    explanation
)
    values(@practice_card_id, @learning_card_id,'Which reading corresponds to あ?','The hiragana あ represents the sound a.');

INSERT INTO practice_options (
    practice_card_id,
    option_text,
    is_correct
)
VALUES
    (@practice_card_id, 'a', TRUE),
    (@practice_card_id, 'i', FALSE),
    (@practice_card_id, 'u', FALSE),
    (@practice_card_id, 'e', FALSE);

SET @study_id = (
    SELECT a.id
    FROM activities a
    JOIN sections s ON a.section_id = s.id
    JOIN lessons l ON s.lesson_id = l.id
    JOIN courses c ON l.course_id = c.id
    WHERE c.code = 'FUNDAMENTALS'
    AND l.lesson_number = 1
    AND s.sort_order = 1
    AND a.activity_type = 'STUDY'
);

SET @practice_id = (
    SELECT a.id
    FROM activities a
    JOIN sections s ON a.section_id = s.id
    JOIN lessons l ON s.lesson_id = l.id
    JOIN courses c ON l.course_id = c.id
    WHERE c.code = 'FUNDAMENTALS'
    AND l.lesson_number = 1
    AND s.sort_order = 1
    AND a.activity_type = 'PRACTICE'
);

SELECT @study_id, @practice_id;

START TRANSACTION;

INSERT INTO cards (
    activity_id,
    title,
    estimated_minutes,
    sort_order
)
VALUES
    (@study_id, 'Hiragana い', 1.00, 2),
    (@study_id, 'Hiragana う', 1.00, 3),
    (@study_id, 'Hiragana え', 1.00, 4),
    (@study_id, 'Hiragana お', 1.00, 5);

SET @learn_i = (
    SELECT id FROM cards
    WHERE activity_id = @study_id AND sort_order = 2
);

SET @learn_u = (
    SELECT id FROM cards
    WHERE activity_id = @study_id AND sort_order = 3
);

SET @learn_e = (
    SELECT id FROM cards
    WHERE activity_id = @study_id AND sort_order = 4
);

SET @learn_o = (
    SELECT id FROM cards
    WHERE activity_id = @study_id AND sort_order = 5
);

INSERT INTO kana_content (
    card_id,
    character_text,
    reading,
    example_word,
    example_meaning
)
VALUES
    (@learn_i, 'い', 'i', 'いぬ', 'Dog'),
    (@learn_u, 'う', 'u', 'うみ', 'Sea'),
    (@learn_e, 'え', 'e', 'えき', 'Station'),
    (@learn_o, 'お', 'o', 'おちゃ', 'Tea');

INSERT INTO cards (
    activity_id,
    title,
    estimated_minutes,
    sort_order
)
VALUES
    (@practice_id, 'Recognize い', 0.50, 2),
    (@practice_id, 'Recognize う', 0.50, 3),
    (@practice_id, 'Recognize え', 0.50, 4),
    (@practice_id, 'Recognize お', 0.50, 5);

SET @practice_i = (
    SELECT id FROM cards
    WHERE activity_id = @practice_id AND sort_order = 2
);

SET @practice_u = (
    SELECT id FROM cards
    WHERE activity_id = @practice_id AND sort_order = 3
);

SET @practice_e = (
    SELECT id FROM cards
    WHERE activity_id = @practice_id AND sort_order = 4
);

SET @practice_o = (
    SELECT id FROM cards
    WHERE activity_id = @practice_id AND sort_order = 5
);

INSERT INTO practice_questions (
    card_id,
    target_learning_card_id,
    question_text,
    explanation
)
VALUES
    (
    @practice_i,
    @learn_i,
    'Which reading corresponds to い?',
    'The hiragana い represents the sound i.'
),
    (
    @practice_u,
    @learn_u,
    'Which reading corresponds to う?',
    'The hiragana う represents the sound u.'
),
    (
    @practice_e,
    @learn_e,
    'Which reading corresponds to え?',
    'The hiragana え represents the sound e.'
),
    (
    @practice_o,
    @learn_o,
    'Which reading corresponds to お?',
    'The hiragana お represents the sound o.'
);

INSERT INTO practice_options (
    practice_card_id,
    option_text,
    is_correct
)
VALUES
    (@practice_i, 'a', FALSE),
    (@practice_i, 'i', TRUE),
    (@practice_i, 'e', FALSE),
    (@practice_i, 'o', FALSE),
    (@practice_u, 'i', FALSE),
    (@practice_u, 'o', FALSE),
    (@practice_u, 'u', TRUE),
    (@practice_u, 'a', FALSE),
    (@practice_e, 'e', TRUE),
    (@practice_e, 'u', FALSE),
    (@practice_e, 'a', FALSE),
    (@practice_e, 'i', FALSE),
    (@practice_o, 'u', FALSE),
    (@practice_o, 'a', FALSE),
    (@practice_o, 'e', FALSE),
    (@practice_o, 'o', TRUE);

SELECT
c.id,
k.character_text,
k.reading,
k.example_word,
k.example_meaning
FROM cards c
JOIN kana_content k ON c.id = k.card_id
WHERE c.activity_id = @study_id
ORDER BY c.sort_order;

SELECT
q.question_text,
o.option_text,
o.is_correct
FROM practice_questions q
JOIN practice_options o
ON q.card_id = o.practice_card_id
JOIN cards c ON c.id = q.card_id
WHERE c.activity_id = @practice_id
ORDER BY c.sort_order, o.id;

COMMIT;
