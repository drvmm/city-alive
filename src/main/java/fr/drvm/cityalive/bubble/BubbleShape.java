package fr.drvm.cityalive.bubble;

import java.util.List;

/**
 * Les morceaux d'une bulle, posés les uns par rapport aux autres, vus par celui qui la lit.
 *
 * <p>Un affichage de texte de Minecraft n'a ni marge ni coins : le fond est fait de deux rectangles croisés,
 * l'un plus large, l'autre plus haut, dont la réunion a des coins entaillés d'un pixel.
 *
 * @param pieces du plus éloigné du lecteur au plus proche
 */
public record BubbleShape(List<Piece> pieces) {

    /** Un pixel de la police, en blocs. */
    private static final double PIXEL = 0.025;
    private static final int LINE = 10;
    /** Marges autour du texte, en pixels. */
    private static final int MARGIN = 5;
    /** Le fond d'un affichage qui ne contient qu'une espace, en pixels : un rectangle à étirer. */
    private static final double BLANK_WIDTH = 5;
    private static final double BLANK_HEIGHT = 10;

    /** Entre l'axe du passant et la pointe de la bulle : ses épaules restent visibles. */
    private static final double BESIDE = 0.42;
    /** Le haut de la bulle reste sous le nom du passant. */
    private static final double TOP = 1.98;
    /** La bulle est tournée vers le lecteur autour de cette hauteur. */
    public static final double MOUTH = 1.5;
    /** Au-dessus du nom. */
    private static final double ABOVE = 2.55;
    /** Vers le lecteur, pour que le passant ne cache pas la bulle. */
    private static final double FORWARD = 0.6;

    public enum Side { RIGHT, LEFT, ABOVE }

    public enum Kind { BACKGROUND, TEXT, TAIL }

    /** @param x vers la droite du lecteur, {@code y} depuis les pieds du passant, {@code z} vers le lecteur */
    public record Piece(Kind kind, double x, double y, double z, double scaleX, double scaleY, String text) {
    }

    /** Largeur d'une bulle, pointe comprise, depuis l'axe du passant. */
    public static double reach(BubbleText text, double size) {
        return BESIDE + (text.width() + 2 * MARGIN + tailWidth()) * PIXEL * size;
    }

    public static BubbleShape of(BubbleText text, double size, Side side) {
        double pixel = PIXEL * size;
        double width = (text.width() + 2 * MARGIN) * pixel;
        // Sous la dernière ligne, le pixel des jambages compte déjà dans la marge.
        double height = (text.lines().size() * LINE + 2 * MARGIN - 2) * pixel;
        double tail = tailWidth() * pixel;
        double center = switch (side) {
            case RIGHT -> BESIDE + tail + width / 2;
            case LEFT -> -(BESIDE + tail + width / 2);
            case ABOVE -> 0;
        };
        double bottom = side == Side.ABOVE ? ABOVE + tail : Math.min(TOP - height, MOUTH - height / 2);
        return new BubbleShape(List.of(
                rectangle(center, bottom + pixel, width, height - 2 * pixel, 0),
                rectangle(center, bottom, width - 2 * pixel, height, 0.002),
                tail(side, bottom, pixel),
                new Piece(Kind.TEXT, center - pixel / 2, bottom + (MARGIN - 1) * pixel, FORWARD + 0.01, size, size,
                        text.joined())));
    }

    private static int tailWidth() {
        return 5;
    }

    private static Piece tail(Side side, double bottom, double pixel) {
        double inset = 2 * pixel;
        return switch (side) {
            case RIGHT -> new Piece(Kind.TAIL, BESIDE + inset, MOUTH - 5 * pixel, FORWARD, pixel / PIXEL, pixel / PIXEL, "◀");
            case LEFT -> new Piece(Kind.TAIL, -BESIDE - inset, MOUTH - 5 * pixel, FORWARD, pixel / PIXEL, pixel / PIXEL, "▶");
            case ABOVE -> new Piece(Kind.TAIL, 0, bottom - 6 * pixel, FORWARD, pixel / PIXEL, pixel / PIXEL, "▼");
        };
    }

    private static Piece rectangle(double center, double bottom, double width, double height, double forward) {
        double scaleX = width / (BLANK_WIDTH * PIXEL);
        double scaleY = height / (BLANK_HEIGHT * PIXEL);
        // Le jeu dessine ce rectangle un demi-pixel trop à droite.
        return new Piece(Kind.BACKGROUND, center - PIXEL / 2 * scaleX, bottom, FORWARD + forward, scaleX, scaleY, " ");
    }
}
