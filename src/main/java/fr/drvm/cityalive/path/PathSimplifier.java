package fr.drvm.cityalive.path;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * Réduit un trajet enregistré pas à pas aux seuls points utiles (Douglas-Peucker en trois dimensions).
 *
 * <p>Une rue droite de cinquante blocs tient alors en une dizaine de points, et un escalier en deux :
 * c'est ce qui rend la marche presque gratuite.
 */
public final class PathSimplifier {

    /** Écart toléré, en blocs, entre le trajet du staff et celui des passants. */
    static final double TOLERANCE = 0.3;
    /** Un point au moins tous les six blocs, pour que les passants puissent s'arrêter ou faire demi-tour. */
    static final double LONGEST_SEGMENT = 6;

    private PathSimplifier() {
    }

    public static List<PathPoint> simplify(List<PathPoint> recorded) {
        if (recorded.size() < 2) {
            return List.copyOf(recorded);
        }
        BitSet kept = new BitSet(recorded.size());
        kept.set(0);
        kept.set(recorded.size() - 1);
        keepCorners(recorded, 0, recorded.size() - 1, kept);

        List<PathPoint> simplified = new ArrayList<>();
        int previous = -1;
        for (int index = kept.nextSetBit(0); index >= 0; index = kept.nextSetBit(index + 1)) {
            if (previous >= 0) {
                addSegment(recorded, previous, index, simplified);
            }
            previous = index;
        }
        return simplified;
    }

    /** Pile explicite plutôt que récursion : un long trajet compte des milliers de points. */
    private static void keepCorners(List<PathPoint> points, int first, int last, BitSet kept) {
        List<int[]> ranges = new ArrayList<>();
        ranges.add(new int[] {first, last});
        while (!ranges.isEmpty()) {
            int[] range = ranges.removeLast();
            int farthest = -1;
            double farthestDistance = TOLERANCE * TOLERANCE;
            for (int i = range[0] + 1; i < range[1]; i++) {
                double distance = distanceSquared(points.get(i), points.get(range[0]), points.get(range[1]));
                if (distance > farthestDistance) {
                    farthestDistance = distance;
                    farthest = i;
                }
            }
            if (farthest >= 0) {
                kept.set(farthest);
                ranges.add(new int[] {range[0], farthest});
                ranges.add(new int[] {farthest, range[1]});
            }
        }
    }

    /** Coupe un segment trop long, et lui donne la plus petite largeur libre rencontrée en route. */
    private static void addSegment(List<PathPoint> recorded, int from, int to, List<PathPoint> simplified) {
        double clearance = Double.MAX_VALUE;
        for (int i = from; i <= to; i++) {
            clearance = Math.min(clearance, recorded.get(i).clearance());
        }
        PathPoint start = recorded.get(from);
        PathPoint end = recorded.get(to);
        if (simplified.isEmpty()) {
            simplified.add(new PathPoint(start.x(), start.y(), start.z(), clearance));
        } else {
            PathPoint corner = simplified.removeLast();
            simplified.add(new PathPoint(corner.x(), corner.y(), corner.z(), Math.min(corner.clearance(), clearance)));
        }
        int parts = Math.max(1, (int) Math.ceil(Math.sqrt(start.distanceSquared(end)) / LONGEST_SEGMENT));
        for (int part = 1; part <= parts; part++) {
            simplified.add(between(start, end, (double) part / parts, clearance));
        }
    }

    static PathPoint between(PathPoint start, PathPoint end, double ratio, double clearance) {
        return new PathPoint(
                start.x() + (end.x() - start.x()) * ratio,
                start.y() + (end.y() - start.y()) * ratio,
                start.z() + (end.z() - start.z()) * ratio,
                clearance);
    }

    static double distanceSquared(PathPoint point, PathPoint start, PathPoint end) {
        return point.distanceSquared(between(start, end, projection(point, start, end), 0));
    }

    /** Où tombe le point sur le segment : 0 au début, 1 à la fin. */
    static double projection(PathPoint point, PathPoint start, PathPoint end) {
        double length = start.distanceSquared(end);
        if (length == 0) {
            return 0;
        }
        double along = (point.x() - start.x()) * (end.x() - start.x())
                + (point.y() - start.y()) * (end.y() - start.y())
                + (point.z() - start.z()) * (end.z() - start.z());
        return Math.clamp(along / length, 0, 1);
    }
}
