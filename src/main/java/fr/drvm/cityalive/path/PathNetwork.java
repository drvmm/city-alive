package fr.drvm.cityalive.path;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

import org.jspecify.annotations.Nullable;

/**
 * Les rues d'un monde : des points reliés par des segments.
 *
 * <p>Un trajet qui en croise ou en rejoint un autre s'y raccorde tout seul, ce qui crée un carrefour.
 */
public final class PathNetwork {

    /** À cette distance d'un chemin existant, un trajet le rejoint au lieu de le doubler. */
    private static final double SNAP = 1;
    /** Les deux bouts d'un trajet se raccordent de plus loin : on s'arrête rarement pile au bon endroit. */
    private static final double END_SNAP = 2.5;
    /** Deux rues qui se croisent avec plus d'écart en hauteur sont l'une au-dessus de l'autre. */
    private static final double SAME_LEVEL = 1.2;
    private static final double ON_THE_WAY = 0.75;
    /** Un trajet ne se raccorde pas à ce qu'il vient lui-même de parcourir. */
    private static final double OWN_TRAIL = 4;

    private final Map<Integer, PathNode> nodes = new LinkedHashMap<>();
    private final List<PathLink> links = new ArrayList<>();
    private int nextId = 1;

    public record NodeData(int id, double x, double y, double z, double clearance) {
    }

    public record LinkData(int first, int second, int weight) {
    }

    /** Copie du réseau, pour l'enregistrer ou revenir en arrière. */
    public record Data(List<NodeData> nodes, List<LinkData> links) {
    }

    public static PathNetwork of(Data data) {
        PathNetwork network = new PathNetwork();
        for (NodeData node : data.nodes()) {
            network.nodes.put(node.id(),
                    new PathNode(node.id(), new PathPoint(node.x(), node.y(), node.z(), node.clearance())));
            network.nextId = Math.max(network.nextId, node.id() + 1);
        }
        for (LinkData link : data.links()) {
            PathNode first = network.nodes.get(link.first());
            PathNode second = network.nodes.get(link.second());
            if (first != null && second != null) {
                network.link(first, second, link.weight());
            }
        }
        return network;
    }

    public Data data() {
        return new Data(
                nodes.values().stream()
                        .map(node -> new NodeData(node.id(), node.x(), node.y(), node.z(), node.point().clearance()))
                        .toList(),
                links.stream()
                        .map(link -> new LinkData(link.first().id(), link.second().id(), link.weight()))
                        .toList());
    }

    public List<PathLink> links() {
        return Collections.unmodifiableList(links);
    }

    public int nodeCount() {
        return nodes.size();
    }

    public boolean isEmpty() {
        return links.isEmpty();
    }

    public int crossroads() {
        return (int) nodes.values().stream().filter(node -> node.links().size() > 2).count();
    }

    public double length() {
        return links.stream().mapToDouble(PathLink::length).sum();
    }

    /** Ferme aux passants tout ce qui est hors des zones. */
    public void openWhere(Predicate<PathPoint> allowed) {
        nodes.values().forEach(node -> node.open(allowed.test(node.point())));
    }

    /**
     * Ajoute un trajet enregistré par le staff.
     *
     * @return le nombre de segments ajoutés, 0 si tout était déjà connu
     */
    public int add(List<PathPoint> recorded) {
        List<PathPoint> points = PathSimplifier.simplify(recorded);
        if (points.size() < 2) {
            return 0;
        }
        int before = links.size();
        Deque<PathNode> trail = new ArrayDeque<>();
        PathNode previous = null;
        for (int i = 0; i < points.size(); i++) {
            double reach = i == 0 || i == points.size() - 1 ? END_SNAP : SNAP;
            PathNode node = nodeAt(points.get(i), reach, trail);
            if (previous != null && node != previous) {
                connect(previous, node);
            }
            trail.addLast(node);
            while (trail.size() > 1 && trail.getFirst().point().distanceSquared(node.point()) > OWN_TRAIL * OWN_TRAIL) {
                trail.removeFirst();
            }
            previous = node;
        }
        nodes.values().removeIf(node -> node.links().isEmpty());
        return links.size() - before;
    }

    /** Le point existant le plus proche, sinon un point posé sur le segment le plus proche, sinon un nouveau. */
    private PathNode nodeAt(PathPoint point, double reach, Deque<PathNode> trail) {
        PathNode closest = null;
        double closestDistance = reach;
        for (PathNode node : nodes.values()) {
            double distance = node.point().horizontalDistance(point);
            if (distance <= closestDistance && sameLevel(node.point(), point) && !trail.contains(node)) {
                closest = node;
                closestDistance = distance;
            }
        }
        if (closest != null) {
            return closest;
        }
        PathLink street = null;
        PathPoint junction = null;
        for (PathLink link : links) {
            if (trail.contains(link.first()) || trail.contains(link.second())) {
                continue;
            }
            PathPoint projected = project(point, link);
            double distance = projected.horizontalDistance(point);
            if (distance <= closestDistance && sameLevel(projected, point)) {
                street = link;
                junction = projected;
                closestDistance = distance;
            }
        }
        return street != null ? split(street, junction) : create(point);
    }

    /** Relie deux points en passant par ce qui se trouve déjà sur le trajet. */
    private void connect(PathNode start, PathNode end) {
        record Stop(double ratio, PathNode node) {
        }
        List<Stop> stops = new ArrayList<>();
        Set<PathNode> onTheWay = new HashSet<>(List.of(start, end));
        for (PathNode node : nodes.values()) {
            double ratio = PathSimplifier.projection(node.point(), start.point(), end.point());
            if (ratio > 0 && ratio < 1 && !onTheWay.contains(node)
                    && PathSimplifier.distanceSquared(node.point(), start.point(), end.point()) < ON_THE_WAY * ON_THE_WAY) {
                stops.add(new Stop(ratio, node));
                onTheWay.add(node);
            }
        }
        for (PathLink link : List.copyOf(links)) {
            if (onTheWay.contains(link.first()) || onTheWay.contains(link.second())) {
                continue;
            }
            double[] crossing = crossing(start.point(), end.point(), link.first().point(), link.second().point());
            if (crossing != null) {
                PathPoint junction = PathSimplifier.between(link.first().point(), link.second().point(), crossing[1],
                        Math.min(link.first().point().clearance(), link.second().point().clearance()));
                stops.add(new Stop(crossing[0], split(link, junction)));
            }
        }
        stops.sort(Comparator.comparingDouble(Stop::ratio));
        PathNode previous = start;
        for (Stop stop : stops) {
            link(previous, stop.node(), PathLink.NORMAL_WEIGHT);
            previous = stop.node();
        }
        link(previous, end, PathLink.NORMAL_WEIGHT);
    }

    /** Position du croisement sur chacun des deux segments, vus de dessus ; null s'ils ne se croisent pas. */
    private static double @Nullable [] crossing(PathPoint a, PathPoint b, PathPoint c, PathPoint d) {
        double abX = b.x() - a.x();
        double abZ = b.z() - a.z();
        double cdX = d.x() - c.x();
        double cdZ = d.z() - c.z();
        double cross = abX * cdZ - abZ * cdX;
        if (Math.abs(cross) < 1e-9) {
            return null;
        }
        double onAb = ((c.x() - a.x()) * cdZ - (c.z() - a.z()) * cdX) / cross;
        double onCd = ((c.x() - a.x()) * abZ - (c.z() - a.z()) * abX) / cross;
        if (onAb <= 0 || onAb >= 1 || onCd <= 0 || onCd >= 1) {
            return null;
        }
        double heightOnAb = a.y() + (b.y() - a.y()) * onAb;
        double heightOnCd = c.y() + (d.y() - c.y()) * onCd;
        return Math.abs(heightOnAb - heightOnCd) <= SAME_LEVEL ? new double[] {onAb, onCd} : null;
    }

    private PathNode create(PathPoint point) {
        PathNode node = new PathNode(nextId++, point);
        nodes.put(node.id(), node);
        return node;
    }

    private void link(PathNode first, PathNode second, int weight) {
        if (first == second || first.links().stream().anyMatch(link -> link.other(first) == second)) {
            return;
        }
        PathLink link = new PathLink(first, second, weight);
        links.add(link);
        first.links().add(link);
        second.links().add(link);
    }

    private void unlink(PathLink link) {
        links.remove(link);
        link.first().links().remove(link);
        link.second().links().remove(link);
    }

    private PathNode split(PathLink link, PathPoint junction) {
        PathNode node = create(junction);
        unlink(link);
        link(link.first(), node, link.weight());
        link(node, link.second(), link.weight());
        return node;
    }

    private static PathPoint project(PathPoint point, PathLink link) {
        PathPoint first = link.first().point();
        PathPoint second = link.second().point();
        return PathSimplifier.between(first, second, PathSimplifier.projection(point, first, second),
                Math.min(first.clearance(), second.clearance()));
    }

    private static boolean sameLevel(PathPoint first, PathPoint second) {
        return Math.abs(first.y() - second.y()) <= SAME_LEVEL;
    }

    public @Nullable PathNode nearestNode(PathPoint point, double reach) {
        return nodes.values().stream()
                .filter(node -> node.point().distanceSquared(point) <= reach * reach)
                .min(Comparator.comparingDouble(node -> node.point().distanceSquared(point)))
                .orElse(null);
    }

    private @Nullable PathLink nearestLink(PathPoint point, double reach) {
        return links.stream()
                .filter(link -> project(point, link).distanceSquared(point) <= reach * reach)
                .min(Comparator.comparingDouble(link -> project(point, link).distanceSquared(point)))
                .orElse(null);
    }

    /** La rue sous les pieds du staff, d'un carrefour ou d'une impasse à l'autre. Vide si aucune n'est proche. */
    public Set<PathLink> street(PathPoint point, double reach) {
        PathLink start = nearestLink(point, reach);
        if (start == null) {
            return Set.of();
        }
        Set<PathLink> street = new HashSet<>();
        street.add(start);
        follow(start, start.first(), street);
        follow(start, start.second(), street);
        return street;
    }

    private static void follow(PathLink start, PathNode end, Set<PathLink> street) {
        PathLink link = start;
        PathNode node = end;
        while (node.links().size() == 2) {
            PathLink arrival = link;
            link = node.links().stream().filter(next -> next != arrival).findFirst().orElseThrow();
            if (!street.add(link)) {
                return;
            }
            node = link.other(node);
        }
    }

    public void remove(Set<PathLink> street) {
        street.forEach(this::unlink);
        nodes.values().removeIf(node -> node.links().isEmpty());
    }

    /** Une rue de poids 3 attire trois fois plus de passants. */
    public void weigh(Set<PathLink> street, int weight) {
        street.forEach(link -> link.weight(weight));
    }

    /**
     * Des endroits au hasard, un par segment au plus, parmi ceux qu'accepte le filtre. Les rues longues et
     * fréquentées sortent plus souvent, et plus tôt dans la liste.
     */
    public List<Spot> randomSpots(RandomGenerator random, Spot.Filter filter, int count) {
        record Draw(Spot spot, double rank) {
        }
        List<Draw> draws = new ArrayList<>();
        for (PathLink link : links) {
            if (!link.open()) {
                continue;
            }
            Spot spot = new Spot(link, random.nextDouble());
            if (filter.accepts(spot.x(), spot.y(), spot.z())) {
                // Tirage pondéré sans remise : le plus petit rang sort en premier.
                draws.add(new Draw(spot, -Math.log(1 - random.nextDouble()) / (link.length() * link.weight())));
            }
        }
        return draws.stream().sorted(Comparator.comparingDouble(Draw::rank)).limit(count).map(Draw::spot).toList();
    }

    /** Longueur d'un trajet, départ compris. */
    public static double length(PathNode start, List<PathNode> route) {
        double length = 0;
        PathNode previous = start;
        for (PathNode node : route) {
            length += Math.sqrt(previous.point().distanceSquared(node.point()));
            previous = node;
        }
        return length;
    }

    /** Le plus court trajet, départ exclu et arrivée comprise. Vide si l'on y est déjà ou si rien n'y mène. */
    public List<PathNode> route(PathNode start, PathNode end) {
        record Step(PathNode node, double distance) {
        }
        Map<PathNode, Double> distances = new HashMap<>(Map.of(start, 0.0));
        Map<PathNode, PathNode> origins = new HashMap<>();
        PriorityQueue<Step> queue = new PriorityQueue<>(Comparator.comparingDouble(Step::distance));
        queue.add(new Step(start, 0));
        while (!queue.isEmpty()) {
            Step step = queue.poll();
            if (step.node() == end) {
                break;
            }
            if (step.distance() > distances.get(step.node())) {
                continue;
            }
            for (PathLink link : step.node().links()) {
                PathNode next = link.other(step.node());
                double distance = step.distance() + link.length();
                if (next.open() && distance < distances.getOrDefault(next, Double.MAX_VALUE)) {
                    distances.put(next, distance);
                    origins.put(next, step.node());
                    queue.add(new Step(next, distance));
                }
            }
        }
        List<PathNode> route = new ArrayList<>();
        for (PathNode node = end; node != start; node = origins.get(node)) {
            if (node == null) {
                return List.of();
            }
            route.add(node);
        }
        return route.reversed();
    }
}
