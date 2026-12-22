package com.tofudev.nori.service;

import java.util.*;

public final class LessonImport {
    // Prevent direct construction of this utility class.
    private LessonImport() {
    }

    public record Question(String prompt, List<String> choices, int key, String explanation, String passage,
            String audio, String transcript, String translation) {
        // Serialize the question into the editable import format.
        public String line() {
            return String.join("|", prompt, String.join("|", choices), String.valueOf(key), explanation, passage, audio,
                    transcript, translation);
        }

        // Build a readable preview of the parsed material.
        public String preview() {
            return prompt + "\n" + String.join("   ·   ", choices) + "\nAnswer  " + choices.get(key - 1) + "   "
                    + explanation + "\n" + String.join(" ", passage, audio, transcript, translation).strip();
        }
    }

    public record Pair(String type, String section, List<String> fields, Question practice) {
    }

    public record Draft(List<Pair> pairs, List<Question> bank) {
        // Build a readable preview of the parsed material.
        public String preview() {
            StringBuilder out = new StringBuilder();
            for (var p : pairs)
                out.append(p.section()).append("  ·  ").append(p.type()).append("\n")
                        .append(String.join("   ", p.fields())).append("\n").append(p.practice().preview())
                        .append("\n\n");
            if (!bank.isEmpty())
                out.append("Assessment bank\n\n");
            for (var q : bank)
                out.append(q.preview()).append("\n\n");
            return out.toString();
        }
    }

    // Reject a row when an import validation rule is not satisfied.
    private static void require(boolean ok, String message) {
        if (!ok)
            throw new IllegalArgumentException(message);
    }

    // Validate the supported audio path and confirm that the resource exists.
    private static void audio(String path) {
        if (path.isEmpty())
            return;
        require(path.length() <= 255 && path.matches("/?audio/[\\p{L}0-9_ /.-]+\\.(mp3|wav|m4a)")
                && !path.contains("..")
                && LessonImport.class.getResource(path.startsWith("/") ? path : "/" + path) != null,
                "Missing or unsupported audio resource " + path);
    }

    // Parse and validate a question with four choices, a key and optional support.
    private static Question question(List<String> f) {
        require(f.size() >= 6 && f.size() <= 11,
                "Expected prompt, four choices, answer number and optional supporting fields.");
        var choices = f.subList(1, 5);
        require(!f.getFirst().isEmpty() && choices.stream().allMatch(v -> !v.isBlank() && v.length() <= 500)
                && choices.stream().distinct().count() == 4,
                "Enter a prompt and four distinct choices of at most 500 characters.");
        require(f.get(5).matches("[1-4]"), "Answer number must be 1 to 4.");
        var extra = new ArrayList<>(f);
        while (extra.size() < 11)
            extra.add("");
        audio(extra.get(8));
        return new Question(f.getFirst(), List.copyOf(choices), Integer.parseInt(f.get(5)), extra.get(6), extra.get(7),
                extra.get(8), extra.get(9), extra.get(10));
    }

    // Convert pipe-separated rows into validated study pairs or assessment questions.
    public static Draft parse(String source, boolean bankOnly) {
        require(source != null && source.length() <= 500_000, "Use a file of at most 500,000 characters.");
        List<Pair> pairs = new ArrayList<>();
        List<Question> bank = new ArrayList<>();
        Set<String> prompts = new HashSet<>();
        Map<String, String> sections = new HashMap<>();
        int line = 0;
        for (String raw : source.replaceFirst("^\ufeff", "").lines().toList()) {
            line++;
            if (raw.isBlank() || raw.stripLeading().startsWith("#"))
                continue;
            try {
                var f = Arrays.stream(raw.split("[|]", -1)).map(String::strip).toList();
                require(f.stream().allMatch(s -> s.length() <= 12000), "Field too long.");
                if (bankOnly) {
                    var q = question(f);
                    require(prompts.add(q.prompt()), "Duplicate assessment prompt.");
                    bank.add(q);
                    continue;
                }
                // Extended kanji rows append kun’yomi, then zero or more word/reading/meaning triples.
                boolean extended = f.getFirst().equals("KANJI") && f.size() >= 13;
                require(extended || (f.size() >= 11 && f.size() <= 12),
                        "Expected type, section, three content fields, prompt, choices A–D, key and optional explanation.");
                String type = f.get(0), section = f.get(1);
                require(!section.isBlank() && section.length() <= 150, "Enter a section title up to 150 characters.");
                sections.putIfAbsent(section, type);
                require(sections.get(section).equals(type), "Use a different section title for each type.");
                var fields = f.subList(2, 5);
                int[] limits = switch (type) {
                case "KANA" -> new int[] { 10, 30, 100 };
                case "VOCABULARY" -> new int[] { 150, 150, 255 };
                case "GRAMMAR" -> new int[] { 255, 12000, 12000 };
                case "KANJI" -> new int[] { 10, 12000, 12000 };
                case "READING" -> new int[] { 12000, 12000, 12000 };
                case "LISTENING" -> new int[] { 255, 12000, 12000 };
                default -> throw new IllegalArgumentException("Unknown study type " + type);
                };
                for (int i = 0; i < 3; i++)
                    require(fields.get(i).length() <= limits[i],
                            "Content field " + (i + 1) + " exceeds " + limits[i] + " characters.");
                require(!fields.get(0).isBlank() && !fields.get(1).isBlank()
                        && (!fields.get(2).isBlank() || Set.of("KANA", "KANJI", "READING").contains(type)),
                        "Fill in required study fields.");
                if (type.equals("LISTENING") && !N5Listening.VOICE.equals(fields.getFirst()))
                    audio(fields.getFirst());
                if (type.equals("LISTENING")) {
                    fields = List.of(fields.getFirst(), fields.get(1).replace('¶', '\n'),
                            fields.get(2).replace('¶', '\n'));
                }
                // A passage uses ¶ for paragraph breaks in the one-line lesson format.
                if (type.equals("READING")) {
                    fields = List.of(fields.get(0).replace('¶', '\n'), fields.get(1).replace('¶', '\n'), fields.get(2));
                }
                if (extended) {
                    var extra = f.subList(12, f.size());
                    require((extra.size() - 1) % 3 == 0 && extra.stream().noneMatch(String::isBlank),
                            "Enter a kun reading followed by complete word, reading and meaning groups.");
                    fields = new ArrayList<>(fields);
                    fields.addAll(extra);
                }
                pairs.add(
                        new Pair(type, section, List.copyOf(fields), question(f.subList(5, extended ? 12 : f.size()))));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Line " + line + " • " + e.getMessage());
            }
        }
        require(bankOnly ? !bank.isEmpty() : !pairs.isEmpty(), "Enter at least one row.");
        return new Draft(List.copyOf(pairs), List.copyOf(bank));
    }
}
