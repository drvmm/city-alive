package fr.drvm.cityalive.npc;

/** Suit un regard bloc par bloc, jusqu'au premier qui l'arrête. */
final class Sightline {

    @FunctionalInterface
    interface Walls {

        boolean opaque(int x, int y, int z);
    }

    private Sightline() {
    }

    /**
     * La part du trajet qu'on voit : 1 si rien ne cache l'arrivée. Le bloc de départ ne compte pas.
     */
    static double reach(Walls walls, double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        double dx = toX - fromX;
        double dy = toY - fromY;
        double dz = toZ - fromZ;
        int x = floor(fromX);
        int y = floor(fromY);
        int z = floor(fromZ);
        int stepX = dx > 0 ? 1 : -1;
        int stepY = dy > 0 ? 1 : -1;
        int stepZ = dz > 0 ? 1 : -1;
        // Part du trajet pour traverser un bloc dans chaque direction, puis pour atteindre la prochaine face.
        double acrossX = Math.abs(1 / dx);
        double acrossY = Math.abs(1 / dy);
        double acrossZ = Math.abs(1 / dz);
        double nextX = dx == 0 ? Double.MAX_VALUE : acrossX * (dx > 0 ? x + 1 - fromX : fromX - x);
        double nextY = dy == 0 ? Double.MAX_VALUE : acrossY * (dy > 0 ? y + 1 - fromY : fromY - y);
        double nextZ = dz == 0 ? Double.MAX_VALUE : acrossZ * (dz > 0 ? z + 1 - fromZ : fromZ - z);
        while (true) {
            double travelled;
            if (nextX <= nextY && nextX <= nextZ) {
                travelled = nextX;
                nextX += acrossX;
                x += stepX;
            } else if (nextY <= nextZ) {
                travelled = nextY;
                nextY += acrossY;
                y += stepY;
            } else {
                travelled = nextZ;
                nextZ += acrossZ;
                z += stepZ;
            }
            if (travelled >= 1) {
                return 1;
            }
            if (walls.opaque(x, y, z)) {
                return travelled;
            }
        }
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }
}
