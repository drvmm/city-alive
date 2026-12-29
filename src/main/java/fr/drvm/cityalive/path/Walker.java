package fr.drvm.cityalive.path;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.random.RandomGenerator;

import org.jspecify.annotations.Nullable;

/**
 * La marche d'un passant : où il est, vers quel point il va, et ce qu'il choisit aux carrefours.
 *
 * <p>Avancer coûte trois additions. Aucun bloc n'est lu.
 */
public final class Walker {

    private final RandomGenerator random;
    /** De quel côté de la rue il marche, de -1 à 1, pour que les passants ne se suivent pas en file. */
    private final double lane;
    private final Deque<PathNode> route = new ArrayDeque<>();

    private double lateralOffset;
    private double uTurnChance;

    private double x;
    private double y;
    private double z;
    private float yaw;

    private @Nullable PathNode from;
    private @Nullable PathNode to;
    private double directionX;
    private double directionY;
    private double directionZ;
    private double remaining;

    public Walker(RandomGenerator random) {
        this.random = random;
        this.lane = random.nextDouble() * 2 - 1;
    }

    public void habits(double lateralOffset, double uTurnChance) {
        this.lateralOffset = lateralOffset;
        this.uTurnChance = uTurnChance;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double z() {
        return z;
    }

    /** Direction de la marche, en degrés, comme la compte Minecraft : 0 au sud, 90 à l'ouest. */
    public float yaw() {
        return yaw;
    }

    /** Le point que le passant vient d'atteindre ou vers lequel il marche. */
    public @Nullable PathNode heading() {
        return to;
    }

    /** Immobile, hors du réseau. */
    public void standAt(double x, double y, double z, float yaw) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        from = null;
        to = null;
        remaining = 0;
        route.clear();
    }

    /** Dans une rue, en marche vers l'un de ses deux bouts au hasard. */
    public void placeAt(Spot spot) {
        placeAt(spot, random.nextBoolean() ? spot.link().second() : spot.link().first());
    }

    /** Dans une rue, en marche vers ce bout. */
    public void placeAt(Spot spot, PathNode end) {
        standAt(spot.x(), spot.y(), spot.z(), 0);
        from = spot.link().other(end);
        to = end;
        aim();
    }

    public void placeAt(PathNode node) {
        standAt(node.x(), node.y(), node.z(), 0);
        to = node;
    }

    /** Suit cet itinéraire, puis s'arrête à son dernier point. */
    public void follow(List<PathNode> steps) {
        route.clear();
        route.addAll(steps);
    }

    public boolean hasRoute() {
        return !route.isEmpty();
    }

    public void leaveRoute() {
        route.clear();
    }

    /** Quitte le réseau, en ligne droite, pour un endroit proche. */
    public void approach(double x, double y, double z) {
        route.clear();
        aim(x, y, z);
    }

    /** Rejoint le réseau en ligne droite. */
    public void join(PathNode node) {
        from = null;
        to = node;
        aim();
    }

    /**
     * Avance vers le point suivant, sans jamais le dépasser.
     *
     * @return la distance qui reste à parcourir une fois ce point atteint, à reporter sur la rue suivante
     */
    public double advance(double distance) {
        double step = Math.min(distance, remaining);
        x += directionX * step;
        y += directionY * step;
        z += directionZ * step;
        remaining -= step;
        return distance - step;
    }

    /** Vrai une fois au bout de la rue : {@link #turn} choisit la suite. */
    public boolean arrived() {
        return remaining <= 1e-6;
    }

    /** Choisit la rue suivante : celle de l'itinéraire s'il y en a un, sinon une au hasard. */
    public void turn() {
        if (to == null) {
            return;
        }
        PathNode next = route.isEmpty() ? stroll(to) : route.removeFirst();
        if (next != null && next != to) {
            from = to;
            to = next;
            aim();
        }
    }

    /** Évite de revenir sur ses pas, sauf dans une impasse ou par caprice. */
    private @Nullable PathNode stroll(PathNode here) {
        PathNode back = null;
        PathNode chosen = null;
        double total = 0;
        for (PathLink link : here.links()) {
            PathNode next = link.other(here);
            if (!next.open()) {
                continue;
            }
            if (next == from) {
                back = next;
                continue;
            }
            total += link.weight();
            if (random.nextDouble() * total < link.weight()) {
                chosen = next;
            }
        }
        return chosen == null || back != null && random.nextDouble() < uTurnChance ? back : chosen;
    }

    private void aim() {
        if (to == null) {
            return;
        }
        double streetX = from == null ? 0 : to.x() - from.x();
        double streetZ = from == null ? 0 : to.z() - from.z();
        double width = Math.hypot(streetX, streetZ);
        double aside = width == 0 ? 0 : lane * Math.min(lateralOffset, to.point().clearance()) / width;
        aim(to.x() - streetZ * aside, to.y(), to.z() + streetX * aside);
    }

    private void aim(double targetX, double targetY, double targetZ) {
        double dx = targetX - x;
        double dy = targetY - y;
        double dz = targetZ - z;
        remaining = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (remaining > 0) {
            directionX = dx / remaining;
            directionY = dy / remaining;
            directionZ = dz / remaining;
        }
        if (dx != 0 || dz != 0) {
            yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        }
    }
}
