package fr.drvm.cityalive.bubble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import fr.drvm.cityalive.bubble.BubbleShape.Kind;
import fr.drvm.cityalive.bubble.BubbleShape.Piece;
import fr.drvm.cityalive.bubble.BubbleShape.Side;
import org.junit.jupiter.api.Test;

class BubbleShapeTest {

    private final BubbleText text = BubbleText.wrap("On dit que Zoé vend du blé moins cher.", 120);

    private Piece text(Side side) {
        List<Piece> pieces = BubbleShape.of(text, 0.7, side).pieces();
        return pieces.stream().filter(piece -> piece.kind() == Kind.TEXT).findFirst().orElseThrow();
    }

    @Test
    void theBubbleStaysOnItsSide() {
        assertTrue(text(Side.RIGHT).x() > 0.42);
        assertTrue(text(Side.LEFT).x() < -0.42);
        assertEquals(0, text(Side.ABOVE).x(), 0.02);
    }

    @Test
    void theTextIsInFrontOfItsBackground() {
        for (Piece piece : BubbleShape.of(text, 0.7, Side.RIGHT).pieces()) {
            assertTrue(piece.kind() == Kind.TEXT || piece.z() < text(Side.RIGHT).z());
        }
    }
}
