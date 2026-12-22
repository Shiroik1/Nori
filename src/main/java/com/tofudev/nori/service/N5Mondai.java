package com.tofudev.nori.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

// Textbook exercises after Mondai 1. Each CD track has its own item numbering.
public final class N5Mondai {
    // Prevent direct construction of this utility class.
    private N5Mondai() {
    }

    public record Drill(int track, int item, String title, String image, LessonImport.Question question) {
    }

    private static final Map<Integer, List<Drill>> LESSONS = load();

    // Return the additional textbook listening exercises for the requested chapter.
    public static List<Drill> lesson(int number) {
        return LESSONS.getOrDefault(number, List.of());
    }

    // Read ordered picture, true-or-false and number exercises with their recording paths.
    private static Map<Integer, List<Drill>> load() {
        var result = new HashMap<Integer, List<Drill>>();
        try (var input = N5Mondai.class.getResourceAsStream("/content/n5-mondai.txt");
                var reader = new BufferedReader(
                        new InputStreamReader(Objects.requireNonNull(input), StandardCharsets.UTF_8))) {
            for (String line : reader.lines().toList()) {
                if (line.isBlank() || line.startsWith("#"))
                    continue;
                var f = line.split("[|]", -1);
                int number = Integer.parseInt(f[0]);
                var list = result.computeIfAbsent(number, n -> new ArrayList<>());
                int track = Integer.parseInt(f[1]);
                int item = Integer.parseInt(f[2]);
                int expected = list.isEmpty() || list.getLast().track() != track ? 1 : list.getLast().item() + 1;
                boolean numbers = track == 4;
                boolean verdict = f[3].equals("T") || f[3].equals("F");
                boolean picture = !numbers && !verdict;
                if (item != expected || f.length != (numbers ? 7 : 5) || f[4].isBlank())
                    throw new IllegalStateException("Invalid Mondai row: " + line);
                String base = String.format(Locale.ROOT, "/audio/n5/drills/%02d-%d-%d", number, track, item);
                var choices = numbers ? List.of(f[5], f[6])
                        : verdict ? List.of("True", "False") : List.of("Picture 1", "Picture 2", "Picture 3");
                int key = verdict ? (f[3].equals("T") ? 1 : 2) : Integer.parseInt(f[3]);
                if (key < 1 || key > choices.size())
                    throw new IllegalStateException("Invalid key: " + line);
                String title = numbers ? "Numbers" : verdict ? "True or false" : "Pictures";
                String prompt = numbers ? "Which number or time did you hear?"
                        : verdict ? "Does the statement after the beep match the conversation?"
                                : "Which picture matches the conversation?";
                var question = new LessonImport.Question(prompt, choices, key, f[4], "", base + ".mp3", "", "");
                list.add(new Drill(track, item, title, picture ? base + ".jpg" : "", question));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        result.replaceAll((n, rows) -> List.copyOf(rows));
        return Map.copyOf(result);
    }
}
