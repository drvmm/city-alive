package fr.drvm.cityalive.path;

/**
 * Un endroit où le staff a marché.
 *
 * @param clearance place libre de chaque côté, en blocs : les passants s'écartent d'autant au plus
 */
public record PathPoint(double x, double y, double z, double clearance) {

    double horizontalDistance(PathPoint other) {
        return Math.hypot(x - other.x, z - other.z);
    }

    double distanceSquared(PathPoint other) {
        double dx = x - other.x;
        double dy = y - other.y;
        double dz = z - other.z;
        return dx * dx + dy * dy + dz * dz;
    }
}
