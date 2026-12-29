package fr.drvm.cityalive.bubble;

import java.util.Map;
import java.util.stream.Collectors;

/** La largeur des lettres dans la police de Minecraft, en pixels, espace entre les lettres compris. */
final class GameFont {

    private static final int USUAL = 6;

    private static final Map<Integer, Integer> OTHERS = Map.of(
            2, "¡·;·¦ı!',.:;i|",
            3, "ι‘’‚•´ìíįĺļί`l",
            4, " \u00a0\u00adΙ‑ſ¨ÌÍÎÏîïĪīĮİľŀţŧΪϊ\"()*I[]t{}",
            5, "κ“”„ĸ³ĳĨĩĬĭķłť<>fkªº°²",
            7, "σ–€¶▶◀ÐĐđħŁϔ@~«»",
            8, "ω…¤©®¼½¾ďĦΆΈΉΌΎΏώŉ",
            9, "—",
            10, "ÆæŒœϓ").entrySet().stream()
            .flatMap(widths -> widths.getValue().chars().distinct().mapToObj(letter -> Map.entry(letter, widths.getKey())))
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue, (first, _) -> first));

    private GameFont() {
    }

    static int width(int letter) {
        return OTHERS.getOrDefault(letter, USUAL);
    }

    static int width(String text) {
        return text.codePoints().map(GameFont::width).sum();
    }
}
