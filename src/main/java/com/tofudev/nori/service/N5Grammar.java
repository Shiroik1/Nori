package com.tofudev.nori.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class N5Grammar {
    // Prevent direct construction of this utility class.
    private N5Grammar() {
    }

    public record Pattern(String form, String purpose, String explanation, String japanese, String english) {
    }

    public record Lesson(String title, int page, List<Pattern> patterns, List<String> models, List<String> examples) {
    }

    // PDF page numbers include the front matter. Each Practice A table follows two pages later.
    private static final int[] PAGES = { 29, 37, 45, 55, 63, 71, 79, 89, 97, 105, 113, 121, 133, 141, 149, 157, 167,
            175, 183, 193, 201, 209, 219, 227, 235 };
    private static final List<Lesson> LESSONS = load();

    // Return the grammar patterns and examples for the requested chapter.
    public static Lesson lesson(int number) {
        return LESSONS.get(number - 1);
    }

    // Each # chapter has pattern rows followed by numbered model (=) and exchange (-) translations.
    private static List<Lesson> load() {
        try (var stream = N5Grammar.class.getResourceAsStream("/content/n5-grammar.txt")) {
            var result = new ArrayList<Lesson>();
            String source = new String(Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8);
            for (String chapter : source.split("(?m)^#")) {
                if (chapter.isBlank())
                    continue;
                var lines = chapter.lines().iterator();
                String[] heading = lines.next().split(" ", 2);
                int number = Integer.parseInt(heading[0]);
                if (number != result.size() + 1)
                    throw new IllegalStateException("Unexpected chapter " + number);
                var patterns = new ArrayList<Pattern>();
                var models = new ArrayList<String>();
                var examples = new ArrayList<String>();
                while (lines.hasNext()) {
                    String line = lines.next();
                    if (line.isBlank())
                        continue;
                    if (line.startsWith("="))
                        models.add(line.substring(1));
                    else if (line.startsWith("-"))
                        examples.add(line.substring(1));
                    else {
                        String[] f = line.split("[|]", -1);
                        if (f.length != 5)
                            throw new IllegalStateException("Invalid pattern in lesson " + number);
                        patterns.add(new Pattern(f[0], f[1], f[2], f[3], f[4]));
                    }
                }
                result.add(new Lesson(heading[1], PAGES[number - 1], List.copyOf(patterns), List.copyOf(models),
                        List.copyOf(examples)));
            }
            if (result.size() != PAGES.length)
                throw new IllegalStateException("Missing N5 grammar chapter");
            return List.copyOf(result);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Convert grammar patterns into study rows and purpose-selection questions.
    public static String draft(int number) {
        var patterns = lesson(number).patterns();
        var source = new StringBuilder();
        for (int i = 0; i < patterns.size(); i++) {
            var p = patterns.get(i);
            var random = new Random(1000L * number + i);
            var choices = new ArrayList<>(patterns.stream().map(Pattern::purpose).toList());
            choices.remove(p.purpose());
            Collections.shuffle(choices, random);
            int key = random.nextInt(4);
            choices.add(key, p.purpose());
            source.append(String.join("|", "GRAMMAR", "Grammar", p.form(), p.purpose(),
                    p.explanation() + "   •   " + p.japanese() + " — " + p.english(),
                    "What does this pattern help you do?   " + p.form() + "   •   " + p.japanese(),
                    String.join("|", choices.subList(0, 4)), String.valueOf(key + 1), p.explanation())).append("\n");
        }
        return source.toString();
    }
}
