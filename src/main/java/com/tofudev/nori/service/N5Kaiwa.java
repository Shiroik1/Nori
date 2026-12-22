package com.tofudev.nori.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class N5Kaiwa {
    // Prevent direct construction of this utility class.
    private N5Kaiwa() {
    }

    public record Conversation(String title, String audio, String transcript, String translation,
            LessonImport.Question check) {
    }

    private static final List<Conversation> LESSONS = load();

    // Return the textbook conversation associated with the chapter.
    public static Conversation lesson(int number) {
        return LESSONS.get(number - 1);
    }

    // Read conversation titles, speaker lines, translations and comprehension checks.
    private static List<Conversation> load() {
        try (var stream = N5Kaiwa.class.getResourceAsStream("/content/n5-kaiwa.txt")) {
            var result = new ArrayList<Conversation>();
            var source = new String(Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8);
            for (var block : source.split("\\R\\R+")) {
                var lines = block.lines().filter(line -> !line.startsWith("#")).iterator();
                var header = lines.next().split("[|]");
                int number = result.size() + 1;
                if (header.length != 6 || Integer.parseInt(header[0]) != number)
                    throw new IllegalStateException("Expected Kaiwa " + number);
                var japanese = new StringJoiner("\n");
                var english = new StringJoiner("\n");
                while (lines.hasNext()) {
                    var pair = lines.next().split("[|]");
                    if (pair.length != 2 || pair[0].isBlank() || pair[1].isBlank())
                        throw new IllegalStateException("Incomplete Kaiwa line in lesson " + number);
                    japanese.add(pair[0]);
                    english.add(pair[1]);
                }
                var question = new LessonImport.Question(header[2], List.of(header[3].split("/")),
                        Integer.parseInt(header[4]), header[5], "", "", "", "");
                result.add(new Conversation(header[1], "/audio/n5/Kaiwa/Lesson " + number + ".mp3", japanese.toString(),
                        english.toString(), question));
            }
            return List.copyOf(result);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
