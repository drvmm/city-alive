package fr.drvm.cityalive.rumor;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Remet en forme et contrôle ce que les joueurs écrivent. */
final class Wording {

    private Wording() {
    }

    /** Une seule ligne, sans codes de couleur ni caractères invisibles. */
    static String clean(String text) {
        return text.replaceAll("§.", "").replaceAll("\\p{Cntrl}|\\s", " ").replaceAll("\\p{C}", "").replaceAll(" +", " ").strip();
    }

    /** Compare des mots entiers : interdire « con » laisse passer « concombre ». */
    static boolean contains(String text, List<String> forbidden) {
        String words = words(text);
        return forbidden.stream().map(Wording::words).anyMatch(word -> !word.isBlank() && words.contains(word));
    }

    private static String words(String text) {
        String plain = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        return ' ' + plain.replaceAll("[^\\p{L}\\p{N}]+", " ").strip() + ' ';
    }
}
