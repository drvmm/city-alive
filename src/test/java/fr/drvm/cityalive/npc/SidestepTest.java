package fr.drvm.cityalive.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SidestepTest {

    private static final double STRIDE = 0.22;
    private static final Sidestep.Floor OPEN = (x, z) -> true;

    /** Quelqu'un qui marche droit devant lui le long de l'axe z. */
    private static final class Passer {
        private final Sidestep sidestep = new Sidestep();
        private final double lane;
        private final int way;
        private double z;

        private Passer(double lane, double z, int way) {
            this.lane = lane;
            this.z = z;
            this.way = way;
        }

        private double x() {
            return lane + sidestep.x();
        }

        private double z() {
            return z + sidestep.z();
        }

        private void avoid(double x, double z) {
            sidestep.avoid(x - x(), z - z(), 0, way);
        }

        private void walk() {
            sidestep.step(OPEN);
            z += way * STRIDE;
        }
    }

    @Test
    void twoPassersNeverTouch() {
        for (double shift = -0.6; shift <= 0.6; shift += 0.05) {
            Passer north = new Passer(0, 0, 1);
            Passer south = new Passer(shift, 12, -1);
            for (int i = 0; i < 60; i++) {
                double x = north.x();
                double z = north.z();
                north.avoid(south.x(), south.z());
                south.avoid(x, z);
                north.walk();
                south.walk();
                double gap = Math.hypot(north.x() - south.x(), north.z() - south.z());
                assertTrue(gap >= Sidestep.WIDTH, "décalage " + shift + " : à " + gap);
            }
        }
    }

    /** Deux rues à angle droit : aucun des deux n'a l'autre droit devant lui avant le dernier moment. */
    @Test
    void crossesAtACornerWithoutTouching() {
        for (double late = -1.6; late <= 1.6; late += 0.05) {
            Sidestep north = new Sidestep();
            Sidestep east = new Sidestep();
            for (double z = -6; z < 6; z += STRIDE) {
                double awayX = z + late + east.x() - north.x();
                double awayZ = east.z() - z - north.z();
                double gap = Math.hypot(awayX, awayZ);
                assertTrue(gap >= Sidestep.WIDTH, "retard " + late + " : à " + gap);
                north.avoid(awayX, awayZ, 0, 1);
                north.letPass(awayX, awayZ, -STRIDE, STRIDE);
                east.avoid(-awayX, -awayZ, 1, 0);
                east.letPass(-awayX, -awayZ, STRIDE, -STRIDE);
                north.step(OPEN);
                east.step(OPEN);
            }
        }
    }

    @Test
    void walksAroundSomeoneStandingThenGoesBackToItsPath() {
        Passer passer = new Passer(0, 0, 1);
        for (int i = 0; i < 80; i++) {
            passer.avoid(0, 6);
            double before = passer.x();
            passer.walk();
            assertTrue(Math.abs(passer.x() - before) <= 0.12 + 1e-9);
            assertTrue(Math.hypot(passer.x(), passer.z() - 6) >= Sidestep.WIDTH);
        }
        assertEquals(0, passer.x(), 1e-9);
    }

    @Test
    void isPushedButNotAway() {
        Sidestep sidestep = new Sidestep();
        double player = -1;
        for (int i = 0; i < 40; i++) {
            player += 0.1;
            sidestep.avoid(player - sidestep.x(), 0, 0, 0);
            sidestep.step(OPEN);
            assertTrue(sidestep.x() >= 0 && sidestep.x() <= Sidestep.WIDEST + 1e-9);
        }
        for (int i = 0; i < 40; i++) {
            sidestep.step(OPEN);
        }
        assertEquals(0, sidestep.x());
    }

    /** Un joueur qui marche ou court droit sur quelqu'un d'immobile, sans jamais dévier. */
    @Test
    void letsThroughWhoeverRunsAtIt() {
        for (double pace : new double[] {0.43, 0.56}) {
            for (double shift = -0.5; shift <= 0.5; shift += 0.1) {
                Sidestep sidestep = new Sidestep();
                for (double z = -8; z < 8; z += pace) {
                    double awayX = shift - sidestep.x();
                    double awayZ = z - sidestep.z();
                    assertTrue(Math.hypot(awayX, awayZ) >= 0.55, "décalage " + shift + " : à " + Math.hypot(awayX, awayZ));
                    sidestep.avoid(awayX, awayZ, 0, 0);
                    sidestep.letPass(awayX, awayZ, 0, -pace);
                    sidestep.step(OPEN);
                }
                for (int i = 0; i < 40; i++) {
                    sidestep.step(OPEN);
                }
                assertEquals(0, sidestep.x(), 1e-9);
            }
        }
    }

    /** Venir lui parler ne le fait pas fuir. */
    @Test
    void doesNotMoveForSomeoneWhoStopsInFront() {
        Sidestep sidestep = new Sidestep();
        double z = -8;
        for (int i = 0; i < 40; i++) {
            double pace = Math.min(0.43, Math.max(0, -2.6 - z));
            z += pace;
            sidestep.avoid(0, z, 0, 0);
            sidestep.letPass(0, z, 0, -pace);
            sidestep.step(OPEN);
            assertEquals(0, sidestep.x());
        }
    }

    @Test
    void neverStepsIntoAWall() {
        Sidestep sidestep = new Sidestep();
        for (int i = 0; i < 40; i++) {
            sidestep.avoid(-0.3 - sidestep.x(), 0, 0, 0);
            sidestep.step((x, z) -> x < 0.6);
            assertTrue(sidestep.x() < 0.3);
        }
    }
}
