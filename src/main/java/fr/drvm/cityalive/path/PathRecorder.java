package fr.drvm.cityalive.path;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/** Suit le staff pendant qu'il marche, pour que les passants reprennent ses pas. Montre aussi les chemins connus. */
public final class PathRecorder {

    private static final int PERIOD = 4;
    /** Un point tous les demi-blocs environ. */
    private static final double SPACING = 0.5;
    /** Au-delà, c'est une téléportation : le trajet reprend ailleurs. */
    private static final double LEAP = 4;
    /** Largeur libre mesurée de chaque côté, au plus. */
    private static final double WIDEST = 3;
    private static final double SHOWN_AROUND = 40;
    private static final int SHOWN_EVERY = 3;

    private static final Color TRAIL = Color.fromRGB(0xF2B84B);
    private static final Color STREET = Color.fromRGB(0x5FB8E8);
    private static final Color CROSSROADS = Color.fromRGB(0xE8615F);

    /** Ce qu'il reste d'un enregistrement qu'on arrête. */
    public enum Outcome {
        /** Rien n'était en cours. */
        IDLE,
        /** Personne n'a marché : voler ou aller à cheval ne compte pas. */
        EMPTY,
        KEPT
    }

    private static final class Trail {
        private final World world;
        private final List<PathPoint> points = new ArrayList<>();
        /** Vrai quand un morceau de ce trajet est déjà gardé. */
        private boolean kept;

        Trail(World world) {
            this.world = world;
        }
    }

    private final Plugin plugin;
    /** Reçoit chaque trajet terminé, avec le nom de son monde. */
    private final BiConsumer<String, List<PathPoint>> save;
    private final Function<String, @Nullable PathNetwork> networks;
    private final Map<UUID, Trail> trails = new HashMap<>();
    private final Map<UUID, String> watchers = new HashMap<>();
    private @Nullable BukkitTask task;
    private int turn;

    public PathRecorder(Plugin plugin, Function<String, @Nullable PathNetwork> networks, BiConsumer<String, List<PathPoint>> save) {
        this.plugin = plugin;
        this.networks = networks;
        this.save = save;
    }

    public boolean start(Player player) {
        boolean started = trails.putIfAbsent(player.getUniqueId(), new Trail(player.getWorld())) == null;
        wake();
        return started;
    }

    public Outcome stop(Player player) {
        Trail trail = trails.remove(player.getUniqueId());
        rest();
        if (trail == null) {
            return Outcome.IDLE;
        }
        return finish(trail) ? Outcome.KEPT : Outcome.EMPTY;
    }

    /** @return vrai si les chemins sont maintenant affichés */
    public boolean toggleView(Player player) {
        boolean shown = watchers.remove(player.getUniqueId()) == null;
        if (shown) {
            watchers.put(player.getUniqueId(), player.getName());
        }
        wake();
        rest();
        return shown;
    }

    /** À la déconnexion : ce qui a été marché est gardé. */
    public void forget(Player player) {
        watchers.remove(player.getUniqueId());
        stop(player);
    }

    public void stopAll() {
        trails.values().forEach(this::finish);
        trails.clear();
        watchers.clear();
        rest();
    }

    private void wake() {
        if (task == null && !(trails.isEmpty() && watchers.isEmpty())) {
            task = Bukkit.getScheduler().runTaskTimer(plugin, this::run, 1, PERIOD);
        }
    }

    private void rest() {
        if (task != null && trails.isEmpty() && watchers.isEmpty()) {
            task.cancel();
            task = null;
        }
    }

    /** @return vrai si au moins un morceau du trajet est gardé */
    private boolean finish(Trail trail) {
        if (trail.points.size() > 1) {
            save.accept(trail.world.getName(), List.copyOf(trail.points));
            return true;
        }
        return trail.kept;
    }

    private void run() {
        turn++;
        for (Map.Entry<UUID, Trail> entry : List.copyOf(trails.entrySet())) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) {
                follow(player, entry.getValue());
            }
        }
        if (turn % SHOWN_EVERY == 0) {
            for (UUID id : watchers.keySet()) {
                Player player = Bukkit.getPlayer(id);
                PathNetwork network = player == null ? null : networks.apply(player.getWorld().getName());
                if (network != null) {
                    show(player, network);
                }
            }
        }
    }

    private void follow(Player player, Trail trail) {
        Location feet = player.getLocation();
        PathPoint last = trail.points.isEmpty() ? null : trail.points.getLast();
        PathPoint here = new PathPoint(feet.getX(), feet.getY(), feet.getZ(), 0);
        if (feet.getWorld() != trail.world || last != null && last.distanceSquared(here) > LEAP * LEAP) {
            boolean kept = finish(trail);
            trail = new Trail(feet.getWorld());
            trail.kept = kept;
            trails.put(player.getUniqueId(), trail);
            last = null;
        }
        if (turn % SHOWN_EVERY == 0) {
            draw(player, trail.points.subList(Math.max(0, trail.points.size() - 60), trail.points.size()));
        }
        if (last != null && last.horizontalDistance(here) < SPACING || player.isFlying() || player.isInsideVehicle()) {
            return;
        }
        Double ground = ground(feet);
        if (ground == null) {
            return;
        }
        if (last == null) {
            trail.points.add(new PathPoint(feet.getX(), ground, feet.getZ(), 0));
            return;
        }
        double directionX = feet.getX() - last.x();
        double directionZ = feet.getZ() - last.z();
        if (trail.points.size() == 1) {
            // Au premier point, on ne savait pas encore dans quel sens va la rue.
            trail.points.set(0, measured(trail.world, last, directionX, directionZ));
        }
        PathPoint point = new PathPoint(feet.getX(), ground, feet.getZ(), 0);
        trail.points.add(measured(trail.world, point, directionX, directionZ));
    }

    /** La hauteur du sol sous un joueur, même s'il saute. */
    private static @Nullable Double ground(Location feet) {
        Location above = feet.clone().add(0, 0.2, 0);
        RayTraceResult hit = feet.getWorld().rayTraceBlocks(above, new Vector(0, -1, 0), 1.8, FluidCollisionMode.NEVER, true);
        return hit == null ? null : hit.getHitPosition().getY();
    }

    /** Le même point avec sa place libre des deux côtés : on doit pouvoir y poser les pieds et y tenir debout. */
    private static PathPoint measured(World world, PathPoint point, double directionX, double directionZ) {
        double length = Math.hypot(directionX, directionZ);
        double sideX = -directionZ / length;
        double sideZ = directionX / length;
        double free = 0;
        for (double reach = 0.5; reach <= WIDEST; reach += 0.5) {
            // Une demi-largeur d'épaule en plus : le passant ne frôle pas les murs.
            double far = reach + 0.3;
            if (!walkable(world, point.x() + sideX * far, point.y(), point.z() + sideZ * far)
                    || !walkable(world, point.x() - sideX * far, point.y(), point.z() - sideZ * far)) {
                break;
            }
            free = reach;
        }
        return new PathPoint(point.x(), point.y(), point.z(), free);
    }

    private static boolean walkable(World world, double x, double ground, double z) {
        Location spot = new Location(world, x, ground + 0.1, z);
        Block feet = spot.getBlock();
        Double floor = ground(spot);
        return feet.isPassable() && !feet.isLiquid() && spot.clone().add(0, 1, 0).getBlock().isPassable()
                && floor != null && Math.abs(floor - ground) < 0.3;
    }

    private static void draw(Player player, List<PathPoint> points) {
        points.forEach(point -> dot(player, point.x(), point.y(), point.z(), TRAIL));
    }

    private static void show(Player player, PathNetwork network) {
        Location eyes = player.getLocation();
        PathPoint here = new PathPoint(eyes.getX(), eyes.getY(), eyes.getZ(), 0);
        for (PathLink link : network.links()) {
            PathPoint start = link.first().point();
            PathPoint end = link.second().point();
            if (start.distanceSquared(here) > SHOWN_AROUND * SHOWN_AROUND && end.distanceSquared(here) > SHOWN_AROUND * SHOWN_AROUND) {
                continue;
            }
            int dots = Math.max(1, (int) start.horizontalDistance(end));
            for (int i = 0; i <= dots; i++) {
                PathPoint dot = PathSimplifier.between(start, end, (double) i / dots, 0);
                dot(player, dot.x(), dot.y(), dot.z(), STREET);
            }
            for (PathNode node : List.of(link.first(), link.second())) {
                if (node.links().size() > 2) {
                    dot(player, node.point().x(), node.point().y() + 0.5, node.point().z(), CROSSROADS);
                }
            }
        }
    }

    private static void dot(Player player, double x, double y, double z, Color color) {
        player.spawnParticle(Particle.DUST, x, y + 0.2, z, 1, new Particle.DustOptions(color, color == CROSSROADS ? 2.4f : 1.3f));
    }
}
