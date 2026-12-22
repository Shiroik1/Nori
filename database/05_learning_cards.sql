-- Create learning cards, kana content and practice question options.
-- Individual learning or practice items and their estimated study time.
create table cards (
    id bigint auto_increment primary key,
    activity_id bigint not null,
    title varchar(150) not null,
    estimated_minutes decimal(5,2) not null,
    sort_order int not null,
    is_required boolean not null default true,
    foreign key (activity_id) references activities(id),
    unique (activity_id, sort_order),
    check(estimated_minutes > 0)
);

-- Kana characters, readings and pronunciation examples for study cards.
create table kana_content (
    card_id bigint primary key,
    character_text varchar(10) not null,
    reading varchar(30) not null,
    example_word varchar(100),
    example_meaning varchar(150),
    audio_path varchar(255),
    foreign key (card_id) references cards(id)
);

-- Practice prompts linked to their source learning cards.
create table practice_questions(
    card_id bigint primary key,
    target_learning_card_id bigint not null,
    question_text text not null,
    explanation text,
    foreign key (card_id) references cards(id),
    foreign key (target_learning_card_id) references cards(id)
);

-- Possible answers and the correct-option flag for each practice question.
create table practice_options(
    id bigint auto_increment primary key,
    practice_card_id bigint not null,
    option_text varchar(500) not null,
    is_correct boolean not null default false,
    foreign key (practice_card_id) references practice_questions(card_id)
);
