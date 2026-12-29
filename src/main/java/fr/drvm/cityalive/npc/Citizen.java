package fr.drvm.cityalive.npc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.random.RandomGenerator;

import fr.drvm.cityalive.city.Place;
import fr.drvm.cityalive.config.Settings;
import fr.drvm.cityalive.path.Ground;
import fr.drvm.cityalive.path.PathNode;
import fr.drvm.cityalive.path.Spot;
import fr.drvm.cityalive.path.Walker;
import fr.drvm.cityalive.protocol.Balloon;
import fr.drvm.cityalive.protocol.Ghosts;
import fr.drvm.cityalive.protocol.Puppet;
import fr.drvm.cityalive.skin.Skin;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.jspecify.annotations.Nullable;

/** Un passant en ville. Il n'existe que tant qu'un joueur le voit. */
final class Citizen {

    /** Un joueur ou un passant plus proche attire son regard. */
    private static final double CURIOSITY = 5;
    private static final double EYES = 1.62;
    private static final double HEIGHT = 1.8;
    /** Il s'arrête devant un joueur à cette distance, et attend ce nombre de ticks qu'on lui cède le passage. */
    private static final double COURTESY = 1.7;
    private static final int PATIENCE = 80;
    private static final double PAUSE_WITHIN = 6;

    private enum Pace {
        /** Au hasard des rues. */
        STROLLING,
        /** Vers un lieu précis, en suivant les rues. */
        TRAVELLING,
        /** Les derniers pas, entre la rue et ce lieu. */
        APPROACHING,
        STANDING
    }

    private final NpcDefinition npc;
    private final World world;
    private final Puppet puppet;
    /** Le chemin qu'il suit, ou son poste ; il s'en écarte un peu pour laisser passer. */
    private final Walker walker;
    private final Sidestep sidestep = new Sidestep();
    private final Gaze gaze = new Gaze();
    private final RandomGenerator random;
    private final Settings settings;
    private final double stride;
    private final List<Visitor> viewers = new ArrayList<>();
    private @Nullable Balloon balloon;

    private Pace pace = Pace.STROLLING;
    private @Nullable Place destination;
    private boolean goingHome;
    private boolean gone;
    /** Vrai tant qu'il vient vers un joueur, depuis l'endroit caché où il est apparu. */
    private boolean coming;

    /** Vrai s'il marche : un joueur est assez proche, ou il est attendu quelque part et on peut le voir. */
    private boolean awake;
    private int asleepSince;
    private int pausedUntil;
    /** Distance à marcher avant la prochaine pause, ou l'infini s'il n'en prévoit pas. */
    private double beforePause = Double.POSITIVE_INFINITY;
    private int nextGlance;
    private boolean waiting;
    private int patientUntil;
    /** Son prochain pas sur sa route, ou 0 s'il reste sur place. */
    private double strideX;
    private double strideZ;

    private @Nullable Talk talk;
    private int chatAgainAt;
    /** Ceux à qui il a déjà raconté une rumeur, et jusqu'à quand il ne leur en dit plus. */
    private final Map<UUID, Integer> toldTo = new HashMap<>();

    Citizen(NpcDefinition npc, World world, Skin skin, Settings settings, RandomGenerator random, int now) {
        this.npc = npc;
        this.world = world;
        this.settings = settings;
        this.random = random;
        Settings.Movement movement = settings.movement();
        stride = movement.speed() * Crowd.STEP * (1 + (random.nextDouble() * 2 - 1) * movement.speedVariation());
        walker = new Walker(random);
        walker.habits(movement.lateralOffset(), movement.uTurnChance());
        puppet = new Puppet(world);
        puppet.dress(settings.npcs().showNames() ? Component.text(npc.name()) : null, skin);
        asleepSince = now;
    }

    void strollFrom(Spot spot) {
        walker.placeAt(spot);
        appear();
    }

    /** Part de cette rue par l'un de ses bouts, suit l'itinéraire, puis se promène au hasard. */
    void strollFrom(Spot spot, PathNode end, List<PathNode> route) {
        walker.placeAt(spot, end);
        walker.follow(route);
        coming = true;
        appear();
    }

    /** Reprend sa promenade là où il en était. */
    void strollFrom(Place place, PathNode nearest) {
        walker.standAt(place.x(), place.y(), place.z(), place.yaw());
        walker.join(nearest);
        appear();
    }

    /** Reste là où il apparaît. */
    void standAt(Spot spot) {
        walker.placeAt(spot);
        pace = Pace.STANDING;
        appear();
    }

    void standAt(Place place) {
        settle(place);
        appear();
    }

    private void settle(Place place) {
        walker.standAt(place.x(), place.y(), place.z(), place.yaw());
        destination = place;
        pace = Pace.STANDING;
        nextGlance = 0;
    }

    private void appear() {
        gaze.start(walker.yaw());
        puppet.place(x(), y(), z(), gaze.yaw());
    }

    NpcDefinition npc() {
        return npc;
    }

    int entityId() {
        return puppet.id();
    }

    double x() {
        return walker.x() + sidestep.x();
    }

    double y() {
        return walker.y();
    }

    double z() {
        return walker.z() + sidestep.z();
    }

    List<Visitor> viewers() {
        return viewers;
    }

    /** L'endroit où il est. */
    Place position() {
        return new Place(world.getName(), x(), y(), z(), walker.yaw());
    }

    boolean strolling() {
        return pace == Pace.STROLLING;
    }

    boolean awake() {
        return awake;
    }

    boolean asleepFor(int ticks, int now) {
        return !awake && now - asleepSince >= ticks;
    }

    /** Vrai une fois rentré chez lui : il attend à sa porte qu'on ne le voie plus. */
    boolean gone() {
        return gone;
    }

    @Nullable Place destination() {
        return destination;
    }

    @Nullable PathNode heading() {
        return walker.heading();
    }

    /**
     * Se montre à ceux qui approchent, disparaît pour ceux qui s'éloignent : toujours à leur insu.
     *
     * @param entering vrai s'il entre en scène à l'instant, là où personne ne peut le voir
     */
    void meet(Collection<Visitor> visitors, Backstage backstage, boolean entering, @Nullable Ghosts ghosts, int now) {
        Settings.Npcs distances = settings.npcs();
        boolean watched = false;
        for (Visitor visitor : visitors) {
            double distance = visitor.distanceSquared(x(), y(), z());
            if (distance <= visitor.sight() * visitor.sight()) {
                if (!viewers.contains(visitor) && (entering || backstage.hidesFrom(visitor, x(), y(), z()))) {
                    if (ghosts != null) {
                        ghosts.welcome(visitor, puppet);
                    }
                    puppet.show(visitor);
                    viewers.add(visitor);
                }
                if (coming || distance <= distances.spawnDistance() * distances.spawnDistance()) {
                    visitor.countNeighbour();
                }
            } else if (distance > visitor.farewell() * visitor.farewell()) {
                hideFrom(visitor);
            }
            watched |= distance <= distances.walkDistance() * distances.walkDistance();
        }
        boolean walks = watched || expected() && !viewers.isEmpty();
        if (awake && !walks) {
            asleepSince = now;
            strideX = 0;
            strideZ = 0;
        }
        awake = walks;
    }

    /** En route vers quelque part : s'il s'arrêtait au loin, il n'y arriverait jamais. */
    private boolean expected() {
        return pace == Pace.TRAVELLING || pace == Pace.APPROACHING || coming;
    }

    void hideFrom(Visitor visitor) {
        if (viewers.remove(visitor)) {
            if (talk != null) {
                talk.leave(visitor);
            }
            puppet.hide(visitor);
        }
    }

    void vanish() {
        if (talk != null) {
            talk.end();
        }
        viewers.forEach(puppet::hide);
        viewers.clear();
    }

    /** Se rend quelque part par les rues, puis y reste ou, si c'est chez lui, y disparaît dès qu'on ne le voit plus. */
    void travel(PathNode start, List<PathNode> route, Place place, boolean home) {
        if (walker.heading() == null) {
            walker.join(start);
        }
        walker.follow(route);
        destination = place;
        goingHome = home;
        pausedUntil = 0;
        coming = false;
        pace = Pace.TRAVELLING;
    }

    /**
     * La vie d'un passant pendant {@link Crowd#STEP} ticks.
     *
     * @param others les passants, lui compris, qu'il ne doit pas traverser
     */
    void live(int now, List<Citizen> others) {
        boolean walking = talk == null && pace != Pace.STANDING && now >= pausedUntil;
        if (talk == null && !walking) {
            lookAround(now);
        }
        if (settings.npcs().collision()) {
            makeRoom(others, walking);
        }
        if (talk != null) {
            talk.follow(this);
        } else if (walking && !givesWay(now)) {
            gaze.toward(walker.yaw(), 0);
            if (!gaze.turnsBackOn(walker.yaw())) {
                walk(now);
            }
        }
        gaze.turn();
        puppet.move(viewers, x(), y(), z(), gaze.yaw(), gaze.pitch());
    }

    private void walk(int now) {
        double left = walker.advance(stride);
        if (walker.arrived()) {
            arrive(left);
        }
        beforePause -= stride;
        if (beforePause <= 0) {
            pause(now);
        }
    }

    /** S'écarte de ceux qui le touchent ou vont le heurter et, s'il marche, de ceux sur son chemin. */
    private void makeRoom(List<Citizen> others, boolean walking) {
        double yaw = Math.toRadians(walker.yaw());
        double walkX = walking ? -Math.sin(yaw) : 0;
        double walkZ = walking ? Math.cos(yaw) : 0;
        strideX = walkX * stride;
        strideZ = walkZ * stride;
        double x = x();
        double z = z();
        for (Visitor visitor : viewers) {
            double awayX = visitor.x() - x;
            double awayZ = visitor.z() - z;
            if (Sidestep.near(awayX, awayZ) && visitor.noticeable() && Math.abs(visitor.y() - y()) < HEIGHT) {
                sidestep.avoid(awayX, awayZ, walkX, walkZ);
                sidestep.letPass(awayX, awayZ, strideX - visitor.strideX(), strideZ - visitor.strideZ());
            }
        }
        for (Citizen other : others) {
            double awayX = other.x() - x;
            double awayZ = other.z() - z;
            if (Sidestep.near(awayX, awayZ) && other != this && Math.abs(other.y() - y()) < HEIGHT) {
                sidestep.avoid(awayX, awayZ, walkX, walkZ);
                if (walking && other.walks()) {
                    // À un carrefour, regarder devant soi ne suffit pas : l'autre arrive de côté.
                    sidestep.letPass(awayX, awayZ, strideX - other.strideX, strideZ - other.strideZ);
                }
            }
        }
        sidestep.step((asideX, asideZ) -> Ground.walkable(world, walker.x() + asideX, y(), walker.z() + asideZ));
    }

    private boolean walks() {
        return strideX != 0 || strideZ != 0;
    }

    /** S'arrête devant quelqu'un plutôt que de lui passer au travers, mais pas indéfiniment. */
    private boolean givesWay(int now) {
        Visitor blocking = inTheWay();
        if (blocking == null) {
            waiting = false;
            return false;
        }
        if (!waiting) {
            waiting = true;
            patientUntil = now + PATIENCE;
            lookAt(blocking);
        }
        return now < patientUntil;
    }

    /** Celui qu'il heurterait ; s'ils sont déjà l'un dans l'autre il avance, sinon ils y resteraient. */
    private @Nullable Visitor inTheWay() {
        double yaw = Math.toRadians(walker.yaw());
        double walkX = -Math.sin(yaw);
        double walkZ = Math.cos(yaw);
        for (Visitor visitor : viewers) {
            double distance = visitor.distanceSquared(x(), y(), z());
            if (visitor.noticeable() && distance < COURTESY * COURTESY && distance > Sidestep.WIDTH * Sidestep.WIDTH) {
                double awayX = visitor.x() - x();
                double awayZ = visitor.z() - z();
                if (awayX * walkX + awayZ * walkZ > 0 && Math.abs(awayZ * walkX - awayX * walkZ) < Sidestep.WIDTH) {
                    return visitor;
                }
            }
        }
        return null;
    }

    private void pause(int now) {
        beforePause = Double.POSITIVE_INFINITY;
        if (pace == Pace.STROLLING) {
            pausedUntil = now + (int) (settings.movement().pauseSeconds().pick(random) * 20);
            nextGlance = now + 20;
        }
    }

    private void arrive(double left) {
        switch (pace) {
            case STROLLING -> {
                coming = coming && walker.hasRoute();
                walker.turn();
                walker.advance(left);
                if (beforePause == Double.POSITIVE_INFINITY && random.nextDouble() < settings.movement().pauseChance()) {
                    // Pas sur le point même : tous les passants d'un carrefour s'y arrêteraient les uns dans les autres.
                    beforePause = random.nextDouble() * PAUSE_WITHIN;
                }
            }
            case TRAVELLING -> {
                if (walker.hasRoute()) {
                    walker.turn();
                } else if (destination != null) {
                    walker.approach(destination.x(), destination.y(), destination.z());
                    pace = Pace.APPROACHING;
                }
                walker.advance(left);
            }
            case APPROACHING -> {
                gone = goingHome;
                if (destination != null) {
                    settle(destination);
                }
            }
            case STANDING -> {
            }
        }
    }

    private void lookAround(int now) {
        if (now < nextGlance) {
            return;
        }
        nextGlance = now + 40 + random.nextInt(60);
        for (Visitor visitor : viewers) {
            if (visitor.noticeable() && visitor.distanceSquared(x(), y(), z()) < CURIOSITY * CURIOSITY) {
                lookAt(visitor);
                return;
            }
        }
        gaze.toward(walker.yaw() + random.nextInt(-45, 46), random.nextInt(-8, 9));
    }

    void lookAt(Visitor visitor) {
        lookAt(visitor.x(), visitor.eyeHeight(), visitor.z());
    }

    void lookAt(Citizen other) {
        lookAt(other.x(), other.y() + EYES, other.z());
    }

    private void lookAt(double targetX, double targetY, double targetZ) {
        double dx = targetX - x();
        double dz = targetZ - z();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(targetY - y() - EYES, Math.hypot(dx, dz)));
        gaze.toward(yaw, pitch);
    }

    Balloon balloon() {
        if (balloon == null) {
            balloon = new Balloon(world);
        }
        return balloon;
    }

    @Nullable Talk talk() {
        return talk;
    }

    void join(@Nullable Talk talk) {
        this.talk = talk;
    }

    boolean mayChat(int now) {
        return awake && talk == null && !gone && (pace == Pace.STROLLING || pace == Pace.STANDING) && now >= chatAgainAt;
    }

    void chatAgainAt(int tick) {
        chatAgainAt = tick;
    }

    boolean hasTold(Visitor visitor, int now) {
        return toldTo.getOrDefault(visitor.id(), Integer.MIN_VALUE) > now;
    }

    void told(Visitor visitor, int until) {
        toldTo.put(visitor.id(), until);
    }
}
