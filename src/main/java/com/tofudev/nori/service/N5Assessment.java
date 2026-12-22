package com.tofudev.nori.service;

import com.tofudev.nori.service.LessonImport.Question;
import java.util.*;

// Reproducible, editable question banks. The assessment DAO samples the saved rows.
public final class N5Assessment {
    // Prevent direct construction of this utility class.
    private N5Assessment() {
    }

    // Build four distinct options with a reproducibly shuffled correct answer.
    private static Question choice(String prompt, String answer, List<String> pool, String why, Random random) {
        var options = new ArrayList<>(new LinkedHashSet<>(pool));
        options.remove(answer);
        Collections.shuffle(options, random);
        int index = random.nextInt(4);
        options.add(index, answer);
        return new Question(prompt, List.copyOf(options.subList(0, 4)), index + 1, why, "", "", "", "");
    }

    // Attach a recording and answer-review text to a listening question.
    private static Question listening(Question q, String audio, String transcript, String translation) {
        return new Question(q.prompt(), q.choices(), q.key(), q.explanation(), "", audio, transcript.replace('\n', ' '),
                translation.replace('\n', ' '));
    }

    // Build a balanced editable assessment bank for the selected N5 chapter.
    public static List<Question> lesson(int number) {
        var questions = new ArrayList<Question>();
        var random = new Random(17000L + number);
        var kaiwa = N5Kaiwa.lesson(number);
        for (var reading : N5Reading.lesson(number)) {
            var q = reading.question();
            // A printed Kaiwa would give away the answer to the audio question.
            if (reading.title().equals(kaiwa.title()) || q.prompt().equals(kaiwa.check().prompt()))
                continue;
            questions.add(new Question(q.prompt(), q.choices(), q.key(), q.explanation(),
                    reading.passage().replace('\n', ' '), "", "", ""));
        }
        questions.add(listening(kaiwa.check(), kaiwa.audio(), kaiwa.transcript(), kaiwa.translation()));
        var prompts = N5Listening.lesson(number);
        for (int i = 0; i < prompts.size(); i++) {
            var p = prompts.get(i);
            questions.add(listening(N5Listening.question(number, i), p.audio(), p.japanese(), p.english()));
        }

        var kanji = N5Kanji.lesson(number);
        var readings = kanji.stream().flatMap(k -> k.words().stream()).map(N5Vocabulary.Word::reading).toList();
        var used = new HashSet<String>();
        for (var entry : kanji) {
            for (var word : entry.words()) {
                if (!used.add(word.word()))
                    continue;
                questions.add(choice("How do you read " + word.word() + " (“" + word.meaning() + "”)?", word.reading(),
                        readings, word.word() + " — " + word.reading(), random));
                break;
            }
        }

        var patterns = N5Grammar.lesson(number).patterns();
        var meanings = patterns.stream().map(N5Grammar.Pattern::english).toList();
        for (var p : patterns) {
            if (!used.add(p.japanese()))
                continue;
            questions.add(choice("Choose the translation.  " + p.japanese(), p.english(), meanings,
                    p.form() + " — " + p.explanation(), random));
        }

        var words = new ArrayList<>(N5Vocabulary.lesson(number));
        Collections.shuffle(words, random);
        for (var word : words) {
            if (questions.size() >= 30)
                break;
            if (!used.add(word.meaning()))
                continue;
            var alternatives = words.stream()
                    .filter(w -> !w.meaning().equals(word.meaning()) && !w.reading().equals(word.reading())
                            && !w.word().contains(word.word()) && !word.word().contains(w.word()))
                    .map(N5Vocabulary.Word::word).toList();
            questions.add(choice("Which expression means “" + word.meaning() + "”?", word.word(), alternatives,
                    word.word() + " (" + word.reading() + ") — " + word.meaning(), random));
        }
        if (questions.size() < 30)
            throw new IllegalStateException("Incomplete N5 bank for lesson " + number);
        return List.copyOf(questions);
    }
}
