package com.tofudev.nori.util;

import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import java.io.IOException;

// One active Japanese voice per screen. Ignore callbacks from stopped clips.
public final class VoicePlayer {
    private Process speech;
    private MediaPlayer player;

    // Stop prior playback and play the requested classpath recording.
    public void recording(String path, Label status) {
        stop();
        status.setText("");
        try {
            var url = getClass().getResource(path.startsWith("/") ? path : "/" + path);
            if (url == null) {
                status.setText("Recording unavailable.");
                return;
            }
            var clip = new MediaPlayer(new Media(url.toExternalForm()));
            player = clip;
            clip.setOnError(() -> {
                if (player == clip) {
                    status.setText("Could not play this recording.");
                    stop();
                }
            });
            clip.setOnEndOfMedia(() -> {
                if (player == clip)
                    stop();
            });
            clip.play();
        } catch (RuntimeException ex) {
            stop();
            status.setText("Could not play this recording.");
        }
    }

    // Release the media player and terminate any active speech process.
    public void stop() {
        if (player != null) {
            player.dispose();
            player = null;
        }
        if (speech != null)
            speech.destroy();
        speech = null;
    }

    // Read Japanese text using system speech and report failures safely.
    public void play(String text, Label status) {
        stop();
        status.setText("");
        try {
            speech = JapaneseSpeech.speak(text);
            speech.onExit().thenAccept(process -> Platform.runLater(() -> {
                if (speech != process)
                    return;
                speech = null;
                if (process.exitValue() != 0)
                    status.setText("Japanese voice unavailable. Check your system speech settings.");
            }));
        } catch (IOException e) {
            status.setText("A Japanese system voice is required.");
        }
    }
}
