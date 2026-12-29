package fr.drvm.cityalive.path;

/**
 * Un endroit précis d'un segment.
 *
 * @param ratio 0 au premier point du segment, 1 au second
 */
public record Spot(PathLink link, double ratio) {

    public double x() {
        return between(link.first().x(), link.second().x());
    }

    public double y() {
        return between(link.first().y(), link.second().y());
    }

    public double z() {
        return between(link.first().z(), link.second().z());
    }

    /** Distance jusqu'à l'un des deux bouts du segment. */
    public double distanceTo(PathNode end) {
        return link.length() * (end == link.first() ? ratio : 1 - ratio);
    }

    private double between(double first, double second) {
        return first + (second - first) * ratio;
    }

    /** Les endroits acceptés pour faire apparaître un passant. */
    @FunctionalInterface
    public interface Filter {

        boolean accepts(double x, double y, double z);
    }
}
