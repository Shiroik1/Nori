package com.tofudev.nori.service;

import com.tofudev.nori.service.N5Vocabulary.Word;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class N5Kanji {
    // Prevent direct construction of this utility class.
    private N5Kanji() {
    }

    public record Entry(String character, String meaning, String kun, String on, List<Word> words) {
        // Format the kanji’s kun and on readings for display.
        public String readings() {
            return "Kun’yomi   " + kun + "\nOn’yomi   " + on;
        }
    }

    private static final Map<Integer, List<Entry>> LESSONS = load();

    // Return the kanji entries assigned to the selected chapter.
    public static List<Entry> lesson(int number) {
        return LESSONS.getOrDefault(number, List.of());
    }

    // Read the bundled tab-separated kanji data.
    private static List<String[]> rows(String name) {
        try (var input = N5Kanji.class.getResourceAsStream("/content/" + name + ".tsv");
                var reader = new BufferedReader(
                        new InputStreamReader(Objects.requireNonNull(input), StandardCharsets.UTF_8))) {
            return reader.lines().skip(1).map(line -> line.split("\\t", -1)).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Combine kanji readings, meanings and connected words into chapter lists.
    private static Map<Integer, List<Entry>> load() {
        var words = rows("n5-kanji-words").stream().map(f -> new Word(f[0], f[1], f[2])).toList();
        var lessons = new HashMap<Integer, List<Entry>>();
        for (String[] row : rows("n5-kanji")) {
            String kanji = row[1], base = row[5];
            // Each entry names a starter word, including compounds for bound characters.
            // Keep distinct readings of the same spelling together.
            var matches = words.stream().filter(w -> w.word().contains(kanji)).sorted(Comparator
                    .comparingInt((Word w) -> w.word().equals(base) ? 0 : w.word().length()).thenComparing(Word::word))
                    .toList();
            lessons.computeIfAbsent(Integer.parseInt(row[0]), n -> new ArrayList<>())
                    .add(new Entry(kanji, row[2], row[3], row[4], matches));
        }
        lessons.replaceAll((n, list) -> List.copyOf(list));
        return Map.copyOf(lessons);
    }

    // Generate kanji study rows, connected-word fields and practice questions.
    public static String draft(int number) {
        var entries = lesson(number);
        var source = new StringBuilder();
        for (var entry : entries) {
            var random = new Random(entry.character().codePointAt(0));
            var options = new ArrayList<>(entries.stream().map(Entry::meaning).toList());
            options.remove(entry.meaning());
            Collections.shuffle(options, random);
            int key = random.nextInt(4);
            options.add(key, entry.meaning());
            var base = entry.words().getFirst();
            source.append(String.join("|", "KANJI", "Kanji", entry.character(), entry.meaning(), entry.on(),
                    "What does " + entry.character() + " mean?", String.join("|", options.subList(0, 4)),
                    String.valueOf(key + 1), base.word() + " (" + base.reading() + ") — " + base.meaning(),
                    entry.kun()));
            for (var w : entry.words())
                source.append('|').append(String.join("|", w.word(), w.reading(), w.meaning()));
            source.append('\n');
        }
        return source.toString();
    }
}
