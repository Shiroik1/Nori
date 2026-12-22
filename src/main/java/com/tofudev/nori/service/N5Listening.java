package com.tofudev.nori.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

// Minna no Nihongo I, 問題 1. The student's personal reply is never graded.
public final class N5Listening {
    // Prevent direct construction of this utility class.
    private N5Listening() {
    }

    public static final String VOICE = "tts:ja-JP";

    public record Prompt(String track, String audio, String japanese, String english, String sample) {
    }

    private static final Map<Integer, List<Prompt>> LESSONS = load();

    // Load textbook prompts and construct their ordered audio resource paths.
    private static Map<Integer, List<Prompt>> load() {
        var result = new HashMap<Integer, List<Prompt>>();
        try (var input = N5Listening.class.getResourceAsStream("/content/n5-listening.txt");
                var reader = new BufferedReader(
                        new InputStreamReader(Objects.requireNonNull(input), StandardCharsets.UTF_8))) {
            for (String line : reader.lines().toList()) {
                if (line.isBlank() || line.startsWith("#"))
                    continue;
                var f = line.split("[|]", -1);
                if (f.length != 5 || Arrays.stream(f).anyMatch(String::isBlank))
                    throw new IllegalStateException("Incomplete listening prompt: " + line);
                var list = result.computeIfAbsent(Integer.parseInt(f[0]), n -> new ArrayList<>());
                String path = String.format(Locale.ROOT, "/audio/n5/questions/%02d-%d.mp3", Integer.parseInt(f[0]),
                        list.size() + 1);
                list.add(new Prompt(f[1], path, f[2], f[3], f[4]));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        result.replaceAll((n, list) -> List.copyOf(list));
        return Map.copyOf(result);
    }

    // Return the spoken questions for the requested N5 chapter.
    public static List<Prompt> lesson(int number) {
        return LESSONS.getOrDefault(number, List.of());
    }

    // Use nearby questions as distractors. Stable ordering keeps draft previews reproducible.
    public static LessonImport.Question question(int number, int index) {
        var prompts = lesson(number);
        var item = prompts.get(index);
        var choices = new ArrayList<String>();
        for (var p : prompts)
            if (p != item)
                choices.add(p.english());
        var random = new Random(31L * number + index);
        Collections.shuffle(choices, random);
        choices = new ArrayList<>(choices.subList(0, 3));
        int key = random.nextInt(4);
        choices.add(key, item.english());
        return new LessonImport.Question("Listen and choose the meaning.  ·  CD " + item.track() + " / " + (index + 1),
                List.copyOf(choices), key + 1, "Sample reply  ·  " + item.sample(), "", "", "", "");
    }

    // Older drafts stored the system voice marker. Resolve known prompts without editing saved cards.
    public static String resolveAudio(String path, String transcript) {
        if (!VOICE.equals(path))
            return path;
        if ("週末どこへ遊びに行きたいですか。".equals(transcript))
            return lesson(13).get(3).audio();
        for (var prompts : LESSONS.values())
            for (var item : prompts)
                if (item.japanese().equals(transcript))
                    return item.audio();
        return path;
    }

    // Convert Kaiwa and spoken prompts into editable curriculum import rows.
    public static String draft(int number) {
        var prompts = lesson(number);
        if (prompts.isEmpty())
            return "";
        var out = new StringBuilder();
        var kaiwa = N5Kaiwa.lesson(number);
        append(out, kaiwa.audio(), kaiwa.transcript(), kaiwa.translation(), kaiwa.check());
        for (int i = 0; i < prompts.size(); i++) {
            var item = prompts.get(i);
            append(out, item.audio(), item.japanese(), item.english(), question(number, i));
        }
        return out.toString();
    }

    // Write one listening card and its linked practice question in import format.
    private static void append(StringBuilder out, String path, String transcript, String translation,
            LessonImport.Question q) {
        out.append(String.join("|", "LISTENING", "Listening", path, transcript.replace('\n', '¶'),
                translation.replace('\n', '¶'), q.prompt(), String.join("|", q.choices()), Integer.toString(q.key()),
                q.explanation())).append('\n');
    }
}
