package fr.drvm.cityalive.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

class WalkerTest {

    @Test
    void neverLeavesTheStreet() {
        PathNetwork network = new PathNetwork();
        network.add(PathNetworkTest.walk(0, 64, 0, 30, 64, 0, 30, 64, 30, 0, 64, 30, 0, 64, 0));
        Walker walker = new Walker(new Random(3));
        walker.habits(0.8, 0.05);
        walker.placeAt(network.randomSpots(new Random(4), (x, y, z) -> true, 1).getFirst());
        Set<PathNode> visited = new HashSet<>();
        for (int i = 0; i < 20_000; i++) {
            double beforeX = walker.x();
            double beforeZ = walker.z();
            walker.advance(0.3);
            if (walker.arrived()) {
                visited.add(walker.heading());
                walker.turn();
            }
            assertTrue(Math.hypot(walker.x() - beforeX, walker.z() - beforeZ) <= 0.3 + 1e-9);
            double aside = Math.min(Math.min(Math.abs(walker.x()), Math.abs(walker.x() - 30)),
                    Math.min(Math.abs(walker.z()), Math.abs(walker.z() - 30)));
            assertTrue(aside <= 0.81, "à " + aside + " bloc du chemin");
        }
        assertEquals(network.nodeCount(), visited.size());
    }

    @Test
    void turnsBackAtADeadEnd() {
        PathNetwork network = new PathNetwork();
        network.add(PathNetworkTest.walk(0, 64, 0, 5, 64, 0));
        Walker walker = new Walker(new Random(1));
        walker.habits(0, 0);
        walker.placeAt(network.nearestNode(new PathPoint(0, 64, 0, 0), 1));
        walker.turn();
        assertEquals(-90, walker.yaw(), 1e-3);
        while (!walker.arrived()) {
            assertTrue(walker.x() < 5);
            walker.advance(0.3);
        }
        walker.turn();
        assertEquals(90, walker.yaw(), 1e-3);
    }

    @Test
    void followsItsRouteThenStops() {
        PathNetwork network = new PathNetwork();
        network.add(PathNetworkTest.walk(0, 64, 0, 30, 70, 0));
        PathNode start = network.nearestNode(new PathPoint(0, 64, 0, 0), 1);
        PathNode end = network.nearestNode(new PathPoint(30, 70, 0, 0), 1);
        Walker walker = new Walker(new Random(1));
        walker.habits(0, 0);
        walker.placeAt(start);
        List<PathNode> route = network.route(start, end);
        walker.follow(route);
        walker.turn();
        while (walker.hasRoute() || !walker.arrived()) {
            if (walker.arrived()) {
                walker.turn();
            }
            walker.advance(0.3);
        }
        assertFalse(walker.hasRoute());
        assertEquals(30, walker.x(), 1e-6);
        assertEquals(70, walker.y(), 1e-6);
    }

    @Test
    void leavesTheStreetForAPlaceAndComesBack() {
        PathNetwork network = new PathNetwork();
        network.add(PathNetworkTest.walk(0, 64, 0, 30, 64, 0));
        PathNode corner = network.nearestNode(new PathPoint(0, 64, 0, 0), 1);
        Walker walker = new Walker(new Random(1));
        walker.placeAt(corner);
        walker.approach(-3, 64, 4);
        assertEquals(1, walker.advance(6), 1e-9);
        assertTrue(walker.arrived());
        assertEquals(-3, walker.x(), 1e-9);
        assertEquals(4, walker.z(), 1e-9);
        walker.join(corner);
        walker.advance(6);
        assertEquals(0, walker.x(), 1e-9);
        assertEquals(0, walker.z(), 1e-9);
    }

    @Test
    void comesOutOfAStreetByTheChosenEnd() {
        PathNetwork network = new PathNetwork();
        network.add(PathNetworkTest.walk(0, 64, 0, 30, 64, 0));
        PathNode end = network.nearestNode(new PathPoint(30, 64, 0, 0), 1);
        PathNode start = network.nearestNode(new PathPoint(0, 64, 0, 0), 1);
        List<PathNode> route = network.route(start, end);
        Spot spot = new Spot(start.links().getFirst(), 0.5);
        Walker walker = new Walker(new Random(2));
        walker.habits(0, 0);
        walker.placeAt(spot, route.getFirst());
        walker.follow(route.subList(1, route.size()));
        double x = walker.x();
        while (walker.hasRoute() || !walker.arrived()) {
            walker.advance(0.3);
            assertTrue(walker.x() >= x, "il revient sur ses pas");
            x = walker.x();
            if (walker.arrived() && walker.hasRoute()) {
                walker.turn();
            }
        }
        assertEquals(30, walker.x(), 1);
    }
}
