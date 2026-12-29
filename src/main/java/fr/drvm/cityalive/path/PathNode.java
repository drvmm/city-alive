package fr.drvm.cityalive.path;

import java.util.ArrayList;
import java.util.List;

/** Un point du réseau et les segments qui en partent. Un carrefour en a au moins trois. */
public final class PathNode {

    private final int id;
    private final PathPoint point;
    private final List<PathLink> links = new ArrayList<>(2);
    private boolean open = true;

    PathNode(int id, PathPoint point) {
        this.id = id;
        this.point = point;
    }

    public int id() {
        return id;
    }

    public PathPoint point() {
        return point;
    }

    public double x() {
        return point.x();
    }

    public double y() {
        return point.y();
    }

    public double z() {
        return point.z();
    }

    public List<PathLink> links() {
        return links;
    }

    /** Faux hors des zones : les passants n'y vont pas. */
    public boolean open() {
        return open;
    }

    void open(boolean open) {
        this.open = open;
    }
}
