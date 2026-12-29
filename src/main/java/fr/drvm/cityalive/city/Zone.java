package fr.drvm.cityalive.city;

import org.jspecify.annotations.Nullable;

/** Un rectangle vu de dessus, bornes comprises. Sans hauteur précisée, il va du sol au ciel. */
public record Zone(String world, int minX, int minZ, int maxX, int maxZ, @Nullable Integer minY, @Nullable Integer maxY) {

    public static Zone between(String world, int x1, int z1, int x2, int z2) {
        return new Zone(world, Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2), null, null);
    }

    public Zone withHeight(int lowest, int highest) {
        return new Zone(world, minX, minZ, maxX, maxZ, Math.min(lowest, highest), Math.max(lowest, highest));
    }

    public boolean contains(double x, double y, double z) {
        return x >= minX && x < maxX + 1.0 && z >= minZ && z < maxZ + 1.0
                && (minY == null || y >= minY) && (maxY == null || y < maxY + 1.0);
    }
}
