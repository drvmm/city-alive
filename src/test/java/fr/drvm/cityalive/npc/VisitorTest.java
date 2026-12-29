package fr.drvm.cityalive.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VisitorTest {

    /** Les bornes du jeu : 64 blocs au plus court, 160 au plus loin. */
    @Test
    void peopleAreDrawnFartherWithALongerViewDistance() {
        assertEquals(64, Visitor.horizon(2));
        assertEquals(64, Visitor.horizon(8));
        assertEquals(96, Visitor.horizon(12));
        assertEquals(160, Visitor.horizon(32));
    }
}
