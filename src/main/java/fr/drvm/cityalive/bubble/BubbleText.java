package fr.drvm.cityalive.bubble;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Un texte coupé en lignes.
 *
 * @param width largeur de la plus longue, en pixels de la police du jeu
 */
public record BubbleText(List<String> lines, int width) {

    /** Les espaces où couper : pas avant « ? », « ! », « : », « ; » ou « » », ni après « « ». */
    private static final Pattern BREAKS = Pattern.compile("(?<!«) ++(?![?!:;»])");

    /** Coupe entre les mots, et au milieu d'un mot seulement s'il ne tient pas sur une ligne. */
    public static BubbleText wrap(String text, int widest) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        int width = 0;
        for (String word : BREAKS.split(text.strip().replace('\n', ' '))) {
            int needed = GameFont.width(word);
            int space = line.isEmpty() ? 0 : GameFont.width(' ');
            if (!line.isEmpty() && width + space + needed > widest) {
                lines.add(line.toString());
                line.setLength(0);
                width = 0;
                space = 0;
            }
            if (space > 0) {
                line.append(' ');
                width += space;
            }
            for (int letter : word.codePoints().toArray()) {
                int size = GameFont.width(letter);
                if (width + size > widest && !line.isEmpty()) {
                    lines.add(line.toString());
                    line.setLength(0);
                    width = 0;
                }
                line.appendCodePoint(letter);
                width += size;
            }
        }
        lines.add(line.toString());
        return new BubbleText(List.copyOf(lines), lines.stream().mapToInt(GameFont::width).max().orElse(0));
    }

    String joined() {
        return String.join("\n", lines);
    }
}
