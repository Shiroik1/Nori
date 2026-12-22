-- Publish the initial curriculum pilot.
-- Publish only the Hiragana pilot after checking that its five kana cards
-- each have a matching practice card with four options and one correct answer.
UPDATE lessons l
JOIN courses c ON c.id = l.course_id
SET l.published = TRUE
WHERE c.code = 'FUNDAMENTALS' AND l.lesson_number = 1
AND (SELECT COUNT(*) FROM sections s JOIN activities a ON a.section_id = s.id
    JOIN cards k ON k.activity_id = a.id
    JOIN kana_content kc ON kc.card_id = k.id
    WHERE s.lesson_id = l.id AND s.sort_order = 1 AND a.activity_type = 'STUDY') = 5
AND (SELECT COUNT(DISTINCT q.target_learning_card_id)
    FROM sections s JOIN activities a ON a.section_id = s.id
    JOIN cards p ON p.activity_id = a.id
    JOIN practice_questions q ON q.card_id = p.id
    JOIN cards k ON k.id = q.target_learning_card_id
    JOIN activities la ON la.id = k.activity_id
    JOIN kana_content kc ON kc.card_id = k.id
    WHERE s.lesson_id = l.id AND s.sort_order = 1
    AND a.activity_type = 'PRACTICE' AND la.activity_type = 'STUDY'
    AND la.section_id = s.id
    AND (SELECT COUNT(*) FROM practice_options o WHERE o.practice_card_id = p.id) = 4
    AND (SELECT COUNT(*) FROM practice_options o WHERE o.practice_card_id = p.id AND o.is_correct = TRUE) = 1) = 5;

SELECT l.title, l.published FROM lessons l JOIN courses c ON c.id = l.course_id
WHERE c.code = 'FUNDAMENTALS' AND l.lesson_number = 1;

use nori;
