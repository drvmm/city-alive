package fr.drvm.cityalive.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GazeTest {

    @Test
    void turnsLittleByLittleTheShortestWay() {
        Gaze gaze = new Gaze();
        gaze.start(170);
        gaze.toward(-100, 0);
        assertFalse(gaze.turnsBackOn(-100));
        gaze.turn();
        assertEquals(-166, gaze.yaw(), 1e-3);
        for (int i = 0; i < 3; i++) {
            gaze.turn();
        }
        assertEquals(-100, gaze.yaw(), 1e-3);
    }

    @Test
    void turnsRoundBeforeWalkingBack() {
        Gaze gaze = new Gaze();
        gaze.start(0);
        gaze.toward(180, 0);
        assertTrue(gaze.turnsBackOn(180));
        for (int i = 0; i < 4; i++) {
            gaze.turn();
        }
        assertFalse(gaze.turnsBackOn(180));
    }
}
