package fr.drvm.cityalive.path;

/** Un segment de chemin entre deux points, à parcourir dans les deux sens. */
public final class PathLink {

    public static final int NORMAL_WEIGHT = 1;

    private final PathNode first;
    private final PathNode second;
    private final double length;
    private int weight;

    PathLink(PathNode first, PathNode second, int weight) {
        this.first = first;
        this.second = second;
        this.length = Math.sqrt(first.point().distanceSquared(second.point()));
        this.weight = weight;
    }

    public PathNode first() {
        return first;
    }

    public PathNode second() {
        return second;
    }

    public PathNode other(PathNode end) {
        return end == first ? second : first;
    }

    public double length() {
        return length;
    }

    /** Plus il est élevé, plus la rue est fréquentée. */
    public int weight() {
        return weight;
    }

    void weight(int weight) {
        this.weight = weight;
    }

    public boolean open() {
        return first.open() && second.open();
    }
}
