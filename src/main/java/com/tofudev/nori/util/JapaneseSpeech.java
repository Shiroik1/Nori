package com.tofudev.nori.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

// The text is passed as data, never as part of a command or script.
public final class JapaneseSpeech {
    // Prevent direct construction of this utility class.
    private JapaneseSpeech() {
    }

    // Start a system Japanese speech process for the given text.
    public static Process speak(String text) throws IOException {
        String os = System.getProperty("os.name");
        ProcessBuilder builder;
        if (os.startsWith("Mac")) {
            builder = new ProcessBuilder("/usr/bin/say", "-v", "Kyoko", "-r", "145", "--", text);
        } else if (os.startsWith("Windows")) {
            String script = """
                    $ErrorActionPreference='Stop'
                    Add-Type -AssemblyName System.Speech
                    $s=New-Object System.Speech.Synthesis.SpeechSynthesizer
                    $v=$s.GetInstalledVoices() | Where-Object { $_.Enabled -and $_.VoiceInfo.Culture.Name -eq 'ja-JP' } | Select-Object -First 1
                    if (!$v) { exit 1 }
                    $s.SelectVoice($v.VoiceInfo.Name)
                    $s.Rate=-2
                    $s.Speak($env:NORI_SPEECH_TEXT)
                    $s.Dispose()
                    """;
            builder = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-EncodedCommand",
                    Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE)));
            builder.environment().put("NORI_SPEECH_TEXT", text);
        } else {
            throw new IOException("No Japanese voice available.");
        }
        return builder.redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
    }
}
