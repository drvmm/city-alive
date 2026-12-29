package fr.drvm.cityalive.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

class PathNetworkTest {

    /** Un trajet en ligne droite, un point tous les 0,2 bloc comme en marchant. */
    static List<PathPoint> walk(double... corners) {
        List<PathPoint> points = new ArrayList<>();
        for (int i = 0; i + 5 < corners.length; i += 3) {
            PathPoint start = new PathPoint(corners[i], corners[i + 1], corners[i + 2], 1);
            PathPoint end = new PathPoint(corners[i + 3], corners[i + 4], corners[i + 5], 1);
            int steps = (int) Math.ceil(Math.sqrt(start.distanceSquared(end)) / 0.2);
            for (int step = i == 0 ? 0 : 1; step <= steps; step++) {
                points.add(PathSimplifier.between(start, end, (double) step / steps, 1));
            }
        }
        return points;
    }

    @Test
    void straightStreetKeepsFewPoints() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 48, 64, 0));
        assertEquals(8, network.links().size());
        assertEquals(48, network.length(), 1e-6);
    }

    @Test
    void crossingStreetsMakeACrossroads() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 20, 64, 0));
        network.add(walk(9, 64, -10, 9, 64, 10));
        assertEquals(1, network.crossroads());
        PathNode crossroads = network.nearestNode(new PathPoint(9, 64, 0, 0), 1.1);
        assertNotNull(crossroads);
        assertEquals(4, crossroads.links().size());
    }

    @Test
    void bridgeDoesNotTouchTheStreetBelow() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 20, 64, 0));
        network.add(walk(9, 70, -10, 9, 70, 10));
        assertEquals(0, network.crossroads());
    }

    @Test
    void endOfAPathJoinsTheNearbyStreet() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 20, 64, 0));
        network.add(walk(9, 64, 12, 9, 64, 2));
        assertEquals(1, network.crossroads());
    }

    @Test
    void walkingTheSameStreetAgainAddsNothing() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 30, 64, 0));
        int links = network.links().size();
        network.add(walk(30, 64, 0.4, 0, 64, 0.4));
        assertEquals(links, network.links().size());
    }

    @Test
    void tightCornerIsNotCut() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 10, 64, 0, 10, 64, 0.8, 0, 64, 0.8));
        PathNode corner = network.nearestNode(new PathPoint(10, 64, 0.8, 0), 0.1);
        assertNotNull(corner);
    }

    @Test
    void streetStopsAtCrossroads() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 40, 64, 0));
        network.add(walk(20, 64, -15, 20, 64, 15));
        network.remove(network.street(new PathPoint(20, 64, 10, 0), 2));
        assertNull(network.nearestNode(new PathPoint(20, 64, 14, 0), 3));
        assertNotNull(network.nearestNode(new PathPoint(20, 64, -14, 0), 3));
        assertEquals(1, network.crossroads());
    }

    @Test
    void routeTakesTheShortestWay() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 10, 64, 0));
        network.add(walk(0, 64, 0, 0, 64, 30, 10, 64, 30, 10, 64, 0));
        PathNode start = network.nearestNode(new PathPoint(0, 64, 0, 0), 1);
        PathNode end = network.nearestNode(new PathPoint(10, 64, 0, 0), 1);
        List<PathNode> route = network.route(start, end);
        assertEquals(end, route.getLast());
        assertTrue(route.stream().allMatch(node -> node.z() < 1));
    }

    @Test
    void closedNodesAreNeverUsed() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 60, 64, 0));
        network.openWhere(point -> point.x() <= 30);
        Random random = new Random(1);
        for (int i = 0; i < 200; i++) {
            Spot spot = network.randomSpots(random, (x, y, z) -> true, 1).getFirst();
            assertNotNull(spot);
            assertTrue(spot.x() <= 30);
        }
        assertTrue(network.route(network.nearestNode(new PathPoint(0, 64, 0, 0), 1),
                network.nearestNode(new PathPoint(60, 64, 0, 0), 1)).isEmpty());
    }

    @Test
    void savedNetworkComesBackIdentical() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 20, 64, 0));
        network.add(walk(9, 64, -10, 9, 64, 10));
        network.weigh(network.street(new PathPoint(0, 64, 0, 0), 1), 3);
        assertEquals(network.data(), PathNetwork.of(network.data()).data());
    }

    @Test
    void busyStreetsAttractMorePeople() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 40, 64, 0));
        network.add(walk(0, 64, 100, 40, 64, 100));
        network.weigh(network.street(new PathPoint(0, 64, 100, 0), 1), 4);
        Random random = new Random(1);
        int busy = 0;
        for (int i = 0; i < 1000; i++) {
            Spot spot = network.randomSpots(random, (x, y, z) -> true, 1).getFirst();
            busy += spot.z() > 50 ? 1 : 0;
        }
        assertEquals(800, busy, 60);
    }

    @Test
    void severalSpotsAreNeverInTheSameStreet() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 40, 64, 0));
        network.add(walk(0, 64, 100, 40, 64, 100));
        List<Spot> spots = network.randomSpots(new Random(1), (x, y, z) -> z < 50, 3);
        assertEquals(3, spots.size());
        assertEquals(3, spots.stream().map(Spot::link).distinct().count());
        assertTrue(spots.stream().allMatch(spot -> spot.z() < 50));
        assertTrue(network.randomSpots(new Random(1), (x, y, z) -> false, 3).isEmpty());
    }

    @Test
    void aSpotKnowsHowFarBothEndsAre() {
        PathNode first = new PathNode(0, new PathPoint(0, 64, 0, 0));
        PathNode second = new PathNode(1, new PathPoint(8, 64, 0, 0));
        Spot spot = new Spot(new PathLink(first, second, 1), 0.25);
        assertEquals(2, spot.distanceTo(first), 1e-9);
        assertEquals(6, spot.distanceTo(second), 1e-9);
    }

    @Test
    void aRouteIsMeasuredFromItsStart() {
        PathNetwork network = new PathNetwork();
        network.add(walk(0, 64, 0, 30, 64, 0, 30, 64, 20));
        PathNode start = network.nearestNode(new PathPoint(0, 64, 0, 0), 1);
        PathNode end = network.nearestNode(new PathPoint(30, 64, 20, 0), 1);
        assertEquals(50, PathNetwork.length(start, network.route(start, end)), 2);
        assertEquals(0, PathNetwork.length(start, List.of()));
    }
}
