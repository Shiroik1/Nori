package com.tofudev.nori.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class N5Reading {
    // Prevent direct construction of this utility class.
    private N5Reading() {
    }

    public record Reading(String source, String title, String passage, String support, String translation,
            LessonImport.Question question) {
    }

    private static final Map<Integer, List<Reading>> LESSONS = load();

    // Return the reading passages for the selected chapter.
    public static List<Reading> lesson(int number) {
        return LESSONS.getOrDefault(number, List.of());
    }

    // Parse passages, translations, reading support and comprehension answers.
    private static Map<Integer, List<Reading>> load() {
        var result = new HashMap<Integer, List<Reading>>();
        try (var stream = N5Reading.class.getResourceAsStream("/content/n5-readings.txt");
                var reader = new BufferedReader(
                        new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#"))
                    continue;
                String[] f = line.split("[|]", -1);
                if (f.length != 10 || Arrays.stream(f).anyMatch(String::isBlank))
                    throw new IllegalStateException("Incomplete reading in lesson " + f[0]);
                int lesson = Integer.parseInt(f[0]);
                String source = f[1].equals("-") ? "Nori original" : "Minna no Nihongo I · p. " + f[1];
                var choices = List.of(f[7].split("/", -1));
                int key = Integer.parseInt(f[8]);
                if (choices.size() != 4 || new HashSet<>(choices).size() != 4 || key < 1 || key > 4)
                    throw new IllegalStateException("Invalid reading question in lesson " + lesson);
                var question = new LessonImport.Question(f[6], choices, key, f[9], "", "", "", "");
                var reading = new Reading(source, f[2], f[3].replace('¶', '\n'), f[4], f[5].replace('¶', '\n'),
                        question);
                result.computeIfAbsent(lesson, n -> new ArrayList<>()).add(reading);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        result.replaceAll((number, list) -> List.copyOf(list));
        return Map.copyOf(result);
    }

    // Build reading import rows while preserving paragraph breaks.
    public static String draft(int number) {
        var source = new StringBuilder();
        for (var r : lesson(number)) {
            var q = r.question();
            String passage = r.title() + "  ·  " + r.source() + "¶" + r.passage().replace('\n', '¶');
            source.append(String.join("|", "READING", "Reading", passage, r.translation().replace('\n', '¶'),
                    r.support(), q.prompt(), String.join("|", q.choices()), Integer.toString(q.key()), q.explanation()))
                    .append('\n');
        }
        return source.toString();
    }
}
