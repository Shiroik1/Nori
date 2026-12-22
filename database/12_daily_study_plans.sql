-- Persist daily study plans and their assigned tasks.
USE nori;
-- Safe to rerun after 11_lesson_assessments.sql.
-- One saved daily plan per student, course and date.
CREATE TABLE IF NOT EXISTS daily_study_plans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    plan_date DATE NOT NULL,
    goal_minutes INT NOT NULL,
    UNIQUE(student_id, course_id, plan_date),
    FOREIGN KEY(student_id) REFERENCES accounts(id),
    FOREIGN KEY(course_id) REFERENCES courses(id),
    CHECK(goal_minutes > 0)
);

-- Ordered learning, practice and assessment tasks for a daily plan.
CREATE TABLE IF NOT EXISTS daily_study_tasks (
    plan_id BIGINT NOT NULL,
    position_no INT NOT NULL,
    task_type VARCHAR(20) NOT NULL,
    lesson_id BIGINT NOT NULL,
    card_id BIGINT NULL,
    origin_date DATE NOT NULL,
    estimated_minutes DECIMAL(7,2) NOT NULL,
    reason VARCHAR(20) NOT NULL,
    PRIMARY KEY(plan_id, position_no),
    FOREIGN KEY(plan_id) REFERENCES daily_study_plans(id),
    FOREIGN KEY(lesson_id) REFERENCES lessons(id),
    FOREIGN KEY(card_id) REFERENCES cards(id),
    CHECK(task_type IN ('STUDY','PRACTICE','REVIEW','ASSESSMENT')),
    CHECK((task_type='ASSESSMENT' AND card_id IS NULL) OR (task_type<>'ASSESSMENT' AND card_id IS NOT NULL)),
    CHECK(estimated_minutes > 0)
);

use nori;
