package fr.drvm.cityalive.bubble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class BubbleTextTest {

    @Test
    void linesAreCutBetweenWords() {
        BubbleText text = BubbleText.wrap("Un trésor dort sous le vieux temple", 80);
        assertEquals("Un trésor dort sous le vieux temple", String.join(" ", text.lines()));
        assertTrue(text.lines().size() > 1);
        assertTrue(text.width() <= 80);
    }

    @Test
    void aVeryLongWordIsCut() {
        BubbleText text = BubbleText.wrap("a".repeat(60), 100);
        assertEquals("a".repeat(60), String.join("", text.lines()));
        assertTrue(text.width() <= 100);
    }

    @Test
    void aShortTextStaysOnOneLine() {
        assertEquals(List.of("Oui."), BubbleText.wrap("  Oui. ", 100).lines());
    }

    @Test
    void punctuationStaysWithItsWord() {
        String text = "« Garde royale », c'est bien ça ? Oui !";
        for (int widest = 60; widest < 240; widest++) {
            List<String> lines = BubbleText.wrap(text, widest).lines();
            assertEquals(text, String.join(" ", lines));
            for (String line : lines) {
                assertTrue(line.matches("[^?!:;»].*[^«]"), line);
            }
        }
    }
}
