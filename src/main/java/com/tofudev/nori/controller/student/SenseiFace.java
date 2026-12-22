package com.tofudev.nori.controller.student;

import com.tofudev.nori.service.StreakService.Mood;
import javafx.animation.FadeTransition;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.util.Duration;

// A rice ball with a nori wrap and a small matcha sprout.
final class SenseiFace {
    // Prevent direct construction of this utility class.
    private SenseiFace() {
    }

    // Draw the mascot in the requested mood on the canvas.
    static void draw(Canvas face, Mood mood) {
        GraphicsContext g = face.getGraphicsContext2D();
        g.clearRect(0, 0, 88, 84);
        g.setFill(Color.web("#B7DCCC"));
        g.fillOval(9, 68, 70, 12);
        g.setFill(Color.web("#589779"));
        g.fillOval(28, 4, 17, 9);
        g.fillOval(43, 1, 15, 11);
        g.setFill(Color.web("#FFFEF7"));
        g.setStroke(Color.web("#487764"));
        g.setLineWidth(2);
        g.beginPath();
        g.moveTo(31, 18);
        g.bezierCurveTo(38, 8, 50, 8, 57, 18);
        g.bezierCurveTo(69, 32, 84, 54, 81, 65);
        g.bezierCurveTo(78, 76, 64, 76, 44, 76);
        g.bezierCurveTo(24, 76, 10, 76, 7, 65);
        g.bezierCurveTo(4, 54, 19, 32, 31, 18);
        g.closePath();
        g.fill();
        g.stroke();
        g.setFill(Color.web("#305548"));
        g.fillRoundRect(30, 60, 28, 16, 5, 5);
        for (int x : new int[] { 30, 58 }) {
            if (mood == Mood.CHEER || mood == Mood.PROUD)
                g.strokeArc(x - 5, 38, 10, 10, 0, 180, ArcType.OPEN);
            else
                g.fillOval(x - 2.5, 39, 5, 7);
        }
        g.setFill(Color.web("#F5B6A9"));
        g.fillOval(16, 47, 12, 6);
        g.fillOval(60, 47, 12, 6);
        if (mood == Mood.FOCUSED) {
            g.strokeOval(20, 33, 20, 18);
            g.strokeOval(48, 33, 20, 18);
            g.strokeLine(40, 41, 48, 41);
        }
        if (mood == Mood.CHEER) {
            g.fillOval(39, 46, 10, 10);
            g.strokeOval(39, 46, 10, 10);
            g.setStroke(Color.web("#BD7C30"));
            for (int x : new int[] { 10, 78 }) {
                g.strokeLine(x - 5, 20, x + 5, 20);
                g.strokeLine(x, 14, x, 26);
            }
        } else
            g.strokeArc(38, 44, 12, mood == Mood.HAPPY ? 12 : 9, 180, 180, ArcType.OPEN);
        FadeTransition fade = new FadeTransition(Duration.millis(220), face);
        fade.setFromValue(0.55);
        fade.setToValue(1);
        fade.play();
    }
}
