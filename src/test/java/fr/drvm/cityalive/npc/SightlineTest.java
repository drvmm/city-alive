package fr.drvm.cityalive.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SightlineTest {

    /** Un mur sans fin, d'un bloc d'épaisseur. */
    private static final Sightline.Walls WALL = (x, y, z) -> x == 10;

    @Test
    void nothingStopsTheEyeInTheOpen() {
        assertEquals(1, Sightline.reach((x, y, z) -> false, 0.5, 65.6, 0.5, 80.5, 61, -40.5));
        assertEquals(1, Sightline.reach(WALL, 0.5, 65, 0.5, -30, 65, 7));
    }

    @Test
    void aWallHidesWhatIsBehind() {
        assertEquals(0.5, Sightline.reach(WALL, 0, 65, 0, 20, 65, 0), 1e-9);
        assertEquals(0.5, Sightline.reach(WALL, 0, 65, 0, 20, 70, 12), 1e-9);
        assertEquals(1, Sightline.reach(WALL, 0, 65, 0, 9.9, 65, 0));
    }

    @Test
    void theEyeLooksBothWays() {
        assertEquals(0.45, Sightline.reach(WALL, 20, 65, 3, 0, 65, 3), 1e-9);
    }

    @Test
    void theStartingBlockDoesNotCount() {
        assertEquals(1, Sightline.reach(WALL, 10.5, 65, 0.5, 14, 65, 0.5));
    }

    @Test
    void lookingStraightUpStopsAtTheCeiling() {
        assertEquals(0.75, Sightline.reach((x, y, z) -> y == 67, 0.5, 64, 0.5, 0.5, 68, 0.5), 1e-9);
    }
}
