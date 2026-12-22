package com.tofudev.nori.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

// Display annotations only. Never modify stored Japanese, search terms or card answers.
public final class Furigana {
    // Prevent direct construction of this utility class.
    private Furigana() {
    }

    public record Part(String text, String kana) {
    }

    private static final Pattern HAN = Pattern.compile("[\\p{IsHan}々]+");
    private static final Pattern RUN = Pattern.compile("[0-9０-９]*[\\p{IsHan}々]+");
    private static final Map<String, String> READINGS = load();
    private static final int MAX_KEY = READINGS.keySet().stream().mapToInt(String::length).max().orElseThrow();

    // Load known readings from the bundled Japanese learning material.
    private static Map<String, String> load() {
        var map = new HashMap<String, String>();
        try (var input = Furigana.class.getResourceAsStream("/content/n5-furigana.tsv");
                var reader = new BufferedReader(
                        new InputStreamReader(Objects.requireNonNull(input), StandardCharsets.UTF_8))) {
            for (String line : reader.lines().toList()) {
                var pair = line.split("\\t");
                map.put(pair[0], pair[1]);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return Map.copyOf(map);
    }

    // Match complete words first. Only split adjacent words when the entire run is known.
    public static List<Part> passage(String text) {
        var result = new ArrayList<Part>();
        var run = RUN.matcher(text);
        int plain = 0;
        while (run.find()) {
            int start = run.start();
            var parts = new ArrayList<Part>();
            while (start < run.end()) {
                int end = Math.min(start + MAX_KEY, run.end());
                while (end > start && !READINGS.containsKey(text.substring(start, end)))
                    end--;
                if (end == start) {
                    if (!Character.isDigit(text.charAt(start)))
                        break;
                    int digits = start;
                    while (start < run.end() && Character.isDigit(text.charAt(start)))
                        start++;
                    parts.add(new Part(text.substring(digits, start), ""));
                } else {
                    String word = text.substring(start, end);
                    parts.add(new Part(word, contextual(word, text, start, end)));
                    start = end;
                }
            }
            if (start < run.end())
                continue;
            if (plain < run.start())
                result.add(new Part(text.substring(plain, run.start()), ""));
            result.addAll(parts);
            plain = run.end();
        }
        if (plain < text.length())
            result.add(new Part(text.substring(plain), ""));
        return result;
    }

    // These changes depend on the adjacent kana or counter, not just the glyph.
    private static String contextual(String word, String text, int start, int end) {
        char before = start > 0 ? text.charAt(start - 1) : ' ';
        char after = end < text.length() ? text.charAt(end) : ' ';
        return switch (word) {
        case "来" -> after == 'る' ? "く" : after == 'な' ? "こ" : "き";
        case "入" -> after == 'れ' ? "い" : "はい";
        case "出" -> "さしすせそ".indexOf(after) >= 0 ? "だ" : "で";
        case "上" -> after == 'が' ? "あ" : "うえ";
        case "下" -> after == 'ろ' ? "お" : "した";
        case "少" -> after == 'し' ? "すこ" : "すく";
        case "後" -> after == 'ろ' ? "うし" : "あと";
        case "土" -> after == ',' ? "ど" : "つち";
        case "木" -> after == ',' ? "もく" : "き";
        case "火" -> after == ',' ? "か" : "ひ";
        case "水" -> after == ',' ? "すい" : "みず";
        case "話" -> "さしすせそ".indexOf(after) >= 0 ? "はな" : "はなし";
        case "着" -> after == 'い' || after == 'く' ? "つ" : "き";
        case "生" -> text.startsWith("け花", end) ? "い" : READINGS.get(word);
        case "年" -> text.startsWith("を取", end) ? "とし" : READINGS.get(word);
        case "何" -> text.startsWith("メートル", end) || text.startsWith("と言", end) || after == 'で' || after == 'の'
                || text.startsWith(" (なん", end) ? "なん" : "なに";
        case "父" -> before == 'お' ? "とう" : "ちち";
        case "母" -> before == 'お' ? "かあ" : "はは";
        case "金" -> before == 'お' ? "かね" : "きん";
        case "人" -> before >= 'ァ' && before <= 'ヶ' ? "じん" : before == '～' || Character.isDigit(before) ? "にん" : "ひと";
        case "１日" -> before == '月' ? "ついたち" : "いちにち";
        case "日" -> before == '～' || Character.isDigit(before) ? "にち" : "ひ";
        case "月" -> before == 'か' || after == ',' ? "げつ" : "がつ";
        case "分" -> after == 'か' || after == 'け' ? "わ" : "ふん";
        default -> READINGS.get(word);
        };
    }

    // A supplied word reading takes priority over the passage dictionary. Kana outside
    // the kanji anchor the reading, so 食べ物 becomes 食(た) + べ + 物(もの).
    public static List<Part> word(String text, String reading) {
        if (reading == null || reading.isBlank())
            return passage(text);
        if (!HAN.matcher(text).find())
            return List.of(new Part(text, ""));
        if (text.contains("・") && !reading.contains("・")) {
            var parts = new ArrayList<Part>();
            for (String variant : text.split("・", -1)) {
                if (!parts.isEmpty())
                    parts.add(new Part("・", ""));
                parts.addAll(word(variant, reading));
            }
            return parts;
        }
        if (text.equals("２、３日"))
            return List.of(new Part("２、", ""), new Part("３日", "さんにち"));
        var runs = RUN.matcher(text);
        int pos = 0;
        var expression = new StringBuilder();
        while (runs.find()) {
            expression.append(Pattern.quote(text.substring(pos, runs.start()))).append("([ぁ-ゖー／]+?)");
            pos = runs.end();
        }
        expression.append(Pattern.quote(text.substring(pos)));
        var kana = Pattern.compile(expression.toString()).matcher(reading);
        if (!kana.matches())
            return List.of(new Part(text, ""));
        var result = new ArrayList<Part>();
        pos = 0;
        runs.reset();
        for (int i = 1; runs.find(); i++) {
            if (pos < runs.start())
                result.add(new Part(text.substring(pos, runs.start()), ""));
            result.add(new Part(runs.group(), kana.group(i)));
            pos = runs.end();
        }
        if (pos < text.length())
            result.add(new Part(text.substring(pos), ""));
        return result;
    }
}
