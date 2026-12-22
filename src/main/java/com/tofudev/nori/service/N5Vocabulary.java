package com.tofudev.nori.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class N5Vocabulary {
    // Prevent direct construction of this utility class.
    private N5Vocabulary() {
    }

    public record Word(String word, String reading, String meaning) {
    }

    private static final Map<Integer, List<Word>> lessons = load();

    // Read the bundled vocabulary rows and group them by N5 chapter.
    private static Map<Integer, List<Word>> load() {
        Map<Integer, List<Word>> result = new HashMap<>();
        try (var input = N5Vocabulary.class.getResourceAsStream("/content/n5-vocabulary.tsv");
                var reader = new BufferedReader(
                        new InputStreamReader(Objects.requireNonNull(input), StandardCharsets.UTF_8))) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\\t", -1);
                int number = Integer.parseInt(fields[0]);
                result.computeIfAbsent(number, k -> new ArrayList<>()).add(new Word(fields[1], fields[2], fields[3]));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        result.replaceAll((n, list) -> List.copyOf(list));
        return Map.copyOf(result);
    }

    // Return the vocabulary list for the requested chapter.
    public static List<Word> lesson(int number) {
        return lessons.getOrDefault(number, List.of());
    }

    // Normalize text for detecting overly similar vocabulary distractors.
    private static String base(String text) {
        return text.replaceAll("[［］（）～、？]|^お", "").replaceAll("\\s*\\(.*", "").toLowerCase(Locale.ROOT);
    }

    // Keep the editable curriculum in the standard lesson import format.
    public static String draft(int number) {
        var words = lesson(number);
        StringBuilder source = new StringBuilder();
        for (int i = 0; i < words.size(); i++) {
            var w = words.get(i);
            List<String> choices = new ArrayList<>();
            var random = new Random(1000L * number + i);
            var pool = new ArrayList<>(words);
            Collections.shuffle(pool, random);
            for (var other : pool) {
                if (base(w.reading()).equals(base(other.reading())) || base(w.meaning()).equals(base(other.meaning()))
                        || choices.contains(other.meaning()))
                    continue;
                choices.add(other.meaning());
                if (choices.size() == 3)
                    break;
            }
            int key = random.nextInt(4);
            choices.add(key, w.meaning());
            source.append(String.join("|", "VOCABULARY", "Vocabulary " + (1 + i / 10), w.word(), w.reading(),
                    w.meaning(), "What does " + w.word() + " mean?", String.join("|", choices),
                    Integer.toString(key + 1), w.reading() + " — " + w.meaning())).append("\n");
        }
        return source.toString();
    }
}
