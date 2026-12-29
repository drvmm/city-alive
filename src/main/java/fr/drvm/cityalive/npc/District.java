package fr.drvm.cityalive.npc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.drvm.cityalive.city.Place;
import fr.drvm.cityalive.config.Settings;
import fr.drvm.cityalive.path.PathLink;
import fr.drvm.cityalive.path.PathNetwork;
import fr.drvm.cityalive.path.PathNode;
import fr.drvm.cityalive.path.PathPoint;
import fr.drvm.cityalive.path.Spot;
import fr.drvm.cityalive.protocol.Ghosts;
import fr.drvm.cityalive.protocol.Walls;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** La ville d'un monde : les joueurs qui s'y trouvent et les passants autour d'eux. */
final class District {

    /** Passants qui apparaissent d'un coup autour d'un joueur déjà là. */
    private static final int ARRIVALS = 2;
    /** Endroits tirés au sort pour en trouver un où entrer en scène. */
    private static final int AUDITIONS = 8;
    /** Un passant n'entre jamais en scène plus près d'un joueur, ni de quelqu'un qui découvre les lieux. */
    private static final int DISTANT = 24;
    private static final int NEARBY = 12;
    /** Largeur de l'anneau, juste au-delà de ce que dessine le jeu, d'où arrivent les passants d'une ville sans cachette. */
    private static final int RING = 16;
    /** Un passant qui arrive vient couper la route du joueur à cette distance. */
    private static final int ENCOUNTER = 8;
    /** Un passant trop loin pour marcher laisse sa place à un autre après ce nombre de ticks. */
    private static final int FORGOTTEN = 300;
    /** Distance maximale entre un lieu et le chemin qui y mène. */
    private static final int DOORSTEP = 24;

    private static final int NIGHTFALL = 13_000;
    private static final int DAWN = 23_000;

    private final Crowd crowd;
    private final World world;
    private final PathNetwork network;
    private final Settings settings;
    /** Seulement si l'on traverse les passants. */
    private final @Nullable Ghosts ghosts;
    private final Talks talks;

    private final Map<UUID, Visitor> visitors = new LinkedHashMap<>();
    /** Joueurs sur place qui ne voient pas les passants : s'ils les affichent, le décor ne leur est pas nouveau. */
    private final Set<UUID> bystanders = new HashSet<>();
    private final List<Citizen> citizens = new ArrayList<>();

    /** Le rectangle hors duquel un joueur ne peut voir aucun passant. */
    private double minX = Double.MAX_VALUE;
    private double minZ = Double.MAX_VALUE;
    private double maxX = -Double.MAX_VALUE;
    private double maxZ = -Double.MAX_VALUE;

    District(Crowd crowd, World world, PathNetwork network, Collection<Place> places) {
        this.crowd = crowd;
        this.world = world;
        this.network = network;
        this.settings = crowd.settings();
        ghosts = settings.npcs().collision() ? null : new Ghosts();
        talks = new Talks(world, settings, crowd.gossip(), crowd.random());
        for (PathLink link : network.links()) {
            if (link.open()) {
                reachesTo(link.first().x(), link.first().z());
                reachesTo(link.second().x(), link.second().z());
            }
        }
        places.forEach(place -> reachesTo(place.x(), place.z()));
    }

    private void reachesTo(double x, double z) {
        int margin = settings.npcs().despawnDistance();
        if (settings.npcs().discreet()) {
            margin = Math.max(margin, (int) Visitor.horizon(world.getViewDistance()) + 2 * RING);
        }
        minX = Math.min(minX, x - margin);
        minZ = Math.min(minZ, z - margin);
        maxX = Math.max(maxX, x + margin);
        maxZ = Math.max(maxZ, z + margin);
    }

    /** Qui est en ville, et qui voit qui. */
    void look(int now) {
        countVisitors(now);
        if (visitors.isEmpty()) {
            return;
        }
        Backstage backstage = new Backstage(new Walls(world)::opaque, settings.npcs().discreet());
        boolean curfew = settings.movement().emptyAtNight() && world.getTime() >= NIGHTFALL && world.getTime() < DAWN;
        for (Citizen citizen : List.copyOf(citizens)) {
            citizen.meet(visitors.values(), backstage, false, ghosts, now);
            if (citizen.viewers().isEmpty() || mayLeave(citizen, curfew, now) && hidden(citizen, backstage)) {
                dismiss(citizen);
            } else {
                direct(citizen, curfew, backstage);
            }
        }
        populate(curfew, backstage, now);
        visitors.values().forEach(Visitor::settled);
        flush();
    }

    private void countVisitors(int now) {
        for (Player player : world.getPlayers()) {
            double x = player.getX();
            double z = player.getZ();
            boolean inside = x >= minX && x <= maxX && z >= minZ && z <= maxZ;
            Visitor visitor = visitors.get(player.getUniqueId());
            if (!inside) {
                if (visitor != null) {
                    forget(player);
                }
            } else if (!crowd.roleplay().includes(player)) {
                if (visitor != null) {
                    forget(player);
                }
                bystanders.add(player.getUniqueId());
            } else if (visitor == null) {
                boolean newcomer = !bystanders.remove(player.getUniqueId()) && !crowd.isRegular(player);
                visitor = new Visitor(player, settings.npcs(), newcomer, now);
                if (ghosts != null) {
                    ghosts.create(visitor);
                }
                visitors.put(player.getUniqueId(), visitor);
            } else {
                visitor.observe(now);
                visitor.forgetNeighbours();
            }
        }
    }

    /** Il s'en va, change de monde ou se déconnecte. */
    void forget(Player player) {
        bystanders.remove(player.getUniqueId());
        Visitor visitor = visitors.remove(player.getUniqueId());
        if (visitor == null) {
            return;
        }
        for (Citizen citizen : List.copyOf(citizens)) {
            citizen.hideFrom(visitor);
            if (citizen.viewers().isEmpty()) {
                dismiss(citizen);
            }
        }
        if (ghosts != null) {
            ghosts.remove(visitor);
        }
        visitor.flush();
    }

    /** Il a été téléporté : le décor change autour de lui. */
    void land(Player player) {
        Visitor visitor = visitors.get(player.getUniqueId());
        if (visitor != null) {
            visitor.land();
        }
    }

    /** Vrai si plus rien ne retient ce passant, sinon le regard des joueurs. */
    private boolean mayLeave(Citizen citizen, boolean curfew, int now) {
        return citizen.talk() == null
                && (citizen.gone() || citizen.strolling() && (curfew || citizen.asleepFor(FORGOTTEN, now)));
    }

    private boolean hidden(Citizen citizen, Backstage backstage) {
        return backstage.hidesFromAll(visitors.values(), citizen.x(), citizen.y(), citizen.z());
    }

    /** Envoie un passant là où l'heure l'appelle. */
    private void direct(Citizen citizen, boolean curfew, Backstage backstage) {
        if (citizen.talk() != null) {
            return;
        }
        boolean home = curfew && citizen.strolling();
        Place target = home ? crowd.home(citizen.npc()) : crowd.appointment(citizen.npc(), world);
        if (target == null || target.equals(citizen.destination())) {
            return;
        }
        PathNode start = citizen.heading() != null ? citizen.heading()
                : network.nearestNode(new PathPoint(citizen.x(), citizen.y(), citizen.z(), 0), DOORSTEP);
        PathNode end = target.world().equals(world.getName())
                ? network.nearestNode(new PathPoint(target.x(), target.y(), target.z(), 0), DOORSTEP) : null;
        List<PathNode> route = start == null || end == null ? List.of() : network.route(start, end);
        if (start != null && (start == end || !route.isEmpty())) {
            citizen.travel(start, route, target, home);
        } else if (!home && hidden(citizen, backstage)) {
            // Aucun chemin n'y mène : il s'éclipse, et réapparaît là-bas.
            dismiss(citizen);
        }
    }

    private void populate(boolean curfew, Backstage backstage, int now) {
        List<NpcDefinition> strollers = new ArrayList<>();
        for (NpcDefinition npc : crowd.absent()) {
            Place post = crowd.appointment(npc, world);
            if (crowd.hasRoom() && resume(npc, post, now)) {
                continue;
            }
            if (post == null) {
                if (crowd.strolls(npc)) {
                    strollers.add(npc);
                }
            } else if (crowd.hasRoom() && post.world().equals(world.getName()) && someoneNear(post)
                    && backstage.hidesFromAll(visitors.values(), post.x(), post.y(), post.z())) {
                arrive(npc, now).standAt(post);
            }
        }
        if (!curfew && !strollers.isEmpty()) {
            // Les regards suivis sont comptés : chacun son tour d'être servi le premier.
            List<Visitor> crowded = new ArrayList<>(visitors.values());
            Collections.shuffle(crowded, crowd.random());
            crowded.forEach(visitor -> surround(visitor, strollers, backstage, now));
        }
        for (Citizen citizen : List.copyOf(citizens)) {
            if (citizen.viewers().isEmpty()) {
                citizen.meet(visitors.values(), backstage, true, ghosts, now);
            }
        }
    }

    /** Remet un passant là où un changement l'a interrompu. Faux s'il n'était pas là, ou ne peut plus y être. */
    private boolean resume(NpcDefinition npc, @Nullable Place post, int now) {
        Place cue = crowd.cue(npc, world);
        if (cue == null) {
            return false;
        }
        if (post != null && post.world().equals(cue.world()) && (post.equals(npc.behavior().post()) || post.equals(cue))) {
            arrive(npc, now).standAt(post);
            return true;
        }
        PathNode nearest = network.nearestNode(new PathPoint(cue.x(), cue.y(), cue.z(), 0), DOORSTEP);
        if (nearest == null) {
            return false;
        }
        arrive(npc, now).strollFrom(cue, nearest);
        return true;
    }

    private boolean someoneNear(Place place) {
        return visitors.values().stream().anyMatch(visitor ->
                visitor.distanceSquared(place.x(), place.y(), place.z()) <= visitor.sight() * visitor.sight());
    }

    private void surround(Visitor visitor, List<NpcDefinition> strollers, Backstage backstage, int now) {
        int missing = settings.npcs().maxPerPlayer() - visitor.neighbours();
        int arrivals = visitor.newcomer() ? missing : Math.min(ARRIVALS, missing);
        for (int i = 0; i < arrivals && !strollers.isEmpty() && crowd.hasRoom(); i++) {
            // Le premier arrive d'une rue devant le joueur, quand l'une d'elles peut le cacher.
            Spot spot = entrance(visitor, i == 0, backstage);
            if (spot == null) {
                return;
            }
            NpcDefinition npc = strollers.remove(crowd.random().nextInt(strollers.size()));
            Citizen citizen = arrive(npc, now);
            if (!crowd.walks(npc)) {
                citizen.standAt(spot);
            } else if (visitor.newcomer()) {
                citizen.strollFrom(spot);
            } else {
                comeAcross(citizen, spot, visitor.ahead(i == 0 ? ENCOUNTER : 0));
            }
        }
    }

    /** Un endroit des chemins d'où entrer en scène sans être vu ; null s'il n'y en a pas pour l'instant. */
    private @Nullable Spot entrance(Visitor visitor, boolean ahead, Backstage backstage) {
        double reach = settings.npcs().spawnDistance();
        double distant = Math.min(DISTANT, reach / 2);
        List<Spot> spots = network.randomSpots(crowd.random(), (x, y, z) ->
                visitor.distanceSquared(x, y, z) <= reach * reach && visitors.values().stream().allMatch(other ->
                        isBeyond(other, other.newcomer() ? Math.min(NEARBY, distant) : distant, x, y, z)), AUDITIONS);
        Comparator<Spot> order = Comparator.comparing(spot -> ahead && !visitor.faces(spot.x(), spot.z()));
        Spot hidden = spots.stream().sorted(order)
                .filter(spot -> backstage.hidesFromAll(visitors.values(), spot.x(), spot.y(), spot.z()))
                .findFirst().orElse(null);
        if (hidden != null || !settings.npcs().discreet()) {
            return hidden;
        }
        double edge = visitor.horizon() + RING;
        List<Spot> faraway = network.randomSpots(crowd.random(), (x, y, z) ->
                visitor.distanceSquared(x, y, z) <= edge * edge && visitors.values().stream().allMatch(other ->
                        isBeyond(other, other.horizon(), x, y, z)), 1);
        return faraway.isEmpty() ? null : faraway.getFirst();
    }

    private static boolean isBeyond(Visitor visitor, double distance, double x, double y, double z) {
        return visitor.distanceSquared(x, y, z) >= distance * distance;
    }

    /** Fait venir un passant de l'endroit où il est caché jusqu'à la rue la plus proche de ce point. */
    private void comeAcross(Citizen citizen, Spot spot, PathPoint meeting) {
        PathNode goal = network.nearestNode(meeting, DOORSTEP);
        PathNode bestEnd = null;
        List<PathNode> bestRoute = List.of();
        double shortest = Double.MAX_VALUE;
        for (PathNode end : List.of(spot.link().first(), spot.link().second())) {
            List<PathNode> route = goal == null || goal == end ? List.of() : network.route(end, goal);
            if (goal == null || goal != end && route.isEmpty()) {
                continue;
            }
            double length = spot.distanceTo(end) + PathNetwork.length(end, route);
            if (length < shortest) {
                shortest = length;
                bestEnd = end;
                bestRoute = route;
            }
        }
        if (bestEnd == null) {
            citizen.strollFrom(spot);
        } else {
            citizen.strollFrom(spot, bestEnd, bestRoute);
        }
    }

    private Citizen arrive(NpcDefinition npc, int now) {
        Citizen citizen = new Citizen(npc, world, crowd.skin(npc), settings, crowd.random(), now);
        citizens.add(citizen);
        crowd.arrived(citizen, this);
        return citizen;
    }

    void dismiss(Citizen citizen) {
        citizen.vanish();
        citizens.remove(citizen);
        crowd.left(citizen);
    }

    void step(int now, boolean frozen, boolean listening) {
        if (citizens.isEmpty()) {
            return;
        }
        talks.advance(now);
        if (!frozen) {
            visitors.values().forEach(Visitor::follow);
            for (Citizen citizen : citizens) {
                if (citizen.awake()) {
                    citizen.live(now, citizens);
                }
            }
            if (listening) {
                talks.listen(visitors.values(), citizens, now);
            }
        }
        flush();
    }

    void address(Player player, Citizen citizen, int now) {
        Visitor visitor = visitors.get(player.getUniqueId());
        if (visitor != null) {
            talks.address(visitor, citizen, now);
        }
    }

    /** Efface tout chez les joueurs. */
    void clear() {
        List.copyOf(citizens).forEach(this::dismiss);
        if (ghosts != null) {
            visitors.values().forEach(ghosts::remove);
        }
        flush();
        visitors.clear();
    }

    private void flush() {
        visitors.values().forEach(Visitor::flush);
    }

    Collection<UUID> visitorIds() {
        return visitors.keySet();
    }

    int visitorCount() {
        return visitors.size();
    }
}
