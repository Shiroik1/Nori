package com.tofudev.nori.controller.student;

import com.tofudev.nori.service.Furigana;
import javafx.geometry.Pos;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import java.util.List;

/** Inline Japanese text. Each annotated word wraps as one unit on the main text baseline. */
final class RubyText extends TextFlow {
    static RubyText passage(String value, String... styles) {
        return new RubyText(value, Furigana.passage(value), styles);
    }

    static RubyText word(String value, String reading, String... styles) {
        return new RubyText(value, Furigana.word(value, reading), styles);
    }

    private RubyText(String value, List<Furigana.Part> parts, String... styles) {
        setAccessibleText(value);
        setMinWidth(0);
        getStyleClass().add("ruby-text");
        getStyleClass().addAll(styles);
        for (var part : parts) {
            Text base = new Text(part.text());
            base.getStyleClass().add("ruby-base");
            getChildren().add(part.kana().isEmpty() ? base : new RubyWord(base, part.kana()));
        }
    }

    boolean hasFurigana() {
        return getChildren().stream().anyMatch(RubyWord.class::isInstance);
    }

    private static final class RubyWord extends VBox {
        private final Text kana;
        private final Text base;

        RubyWord(Text base, String reading) {
            this.base = base;
            kana = new Text(reading);
            kana.getStyleClass().add("ruby-kana");
            setAlignment(Pos.TOP_CENTER);
            setSnapToPixel(false);
            getChildren().addAll(kana, base);
        }

        @Override public double getBaselineOffset() {
            return kana.getLayoutBounds().getHeight() + base.getBaselineOffset();
        }
    }
}
