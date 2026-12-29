package fr.drvm.cityalive.npc;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import fr.drvm.cityalive.city.CityPlan;
import fr.drvm.cityalive.city.Place;
import fr.drvm.cityalive.config.Settings;
import fr.drvm.cityalive.path.PathNetwork;
import fr.drvm.cityalive.rumor.Gossip;
import fr.drvm.cityalive.skin.Skin;
import fr.drvm.cityalive.protocol.Puppet;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jspecify.annotations.Nullable;

/**
 * Le moteur : fait vivre les passants autour des joueurs, et seulement là.
 *
 * <p>Deux tâches. La première regarde de temps en temps qui est en ville. La seconde fait marcher les passants ;
 * elle ne tourne que s'il y en a.
 */
public final class Crowd {

    /** Ticks entre deux pas. Plus espacés que leur glissement à l'écran, la marche paraîtrait saccadée. */
    static final int STEP = Puppet.GLIDE;
    /** Les passants cherchent à qui parler un pas sur six. */
    private static final int LISTENING = 6;

    private record Presence(Citizen citizen, District district) {
    }

    /**
     * @param present passants visibles d'au moins un joueur
     * @param milliseconds temps pris au serveur à chaque tick
     */
    public record Stats(int present, int registered, int visitors, double milliseconds, boolean frozen) {
    }

    private final Plugin plugin;
    private final CityPlan plan;
    private final Census census;
    private final Gossip gossip;
    private final Roleplay roleplay;
    private final Function<NpcDefinition, Skin> skins;
    private final RandomGenerator random;
    private final Meter meter = new Meter();

    private Settings settings;
    private final Map<String, District> districts = new HashMap<>();
    private final Map<String, Presence> present = new HashMap<>();
    private final Map<Integer, Presence> byEntityId = new HashMap<>();
    /** Ceux qu'un changement vient d'interrompre, et où : ils reprennent sur place à la recherche suivante. */
    private final Map<String, Place> cues = new HashMap<>();
    /** Ceux dont l'apparence ou le rôle vient de changer : redessinés à la recherche suivante. */
    private final Set<String> retouched = new HashSet<>();
    /** Joueurs déjà en ville avant ce changement : le décor ne leur est pas nouveau. */
    private final Set<UUID> regulars = new HashSet<>();
    private @Nullable BukkitTask looking;
    private boolean hurried;
    private boolean outdated;
    private @Nullable BukkitTask walking;
    private boolean frozen;
    private int steps;

    public Crowd(Plugin plugin, Settings settings, CityPlan plan, Census census, Gossip gossip,
            Roleplay roleplay, Function<NpcDefinition, Skin> skins, RandomGenerator random) {
        this.plugin = plugin;
        this.settings = settings;
        this.plan = plan;
        this.census = census;
        this.gossip = gossip;
        this.roleplay = roleplay;
        this.skins = skins;
        this.random = random;
    }

    public void configure(Settings settings) {
        this.settings = settings;
        restart();
    }

    /**
     * À chaque changement des chemins, des zones, des lieux ou des mondes : la ville est relue, les passants y restent.
     * Tout se fait en un seul tick, retrait et retour compris : à l'écran, personne ne disparaît.
     */
    public void restart() {
        outdated = true;
        hurry();
    }

    private void rebuild() {
        outdated = false;
        present.forEach((id, presence) -> cues.putIfAbsent(id, presence.citizen().position()));
        districts.values().forEach(district -> regulars.addAll(district.visitorIds()));
        clear();
        for (World world : Bukkit.getWorlds()) {
            PathNetwork network = plan.network(world.getName());
            List<Place> places = placesIn(world);
            if (network != null && !network.isEmpty() || !places.isEmpty()) {
                districts.put(world.getName(),
                        new District(this, world, network == null ? new PathNetwork() : network, places));
            }
        }
        int interval = settings.npcs().checkInterval();
        looking = Bukkit.getScheduler().runTaskTimer(plugin, this::look, interval, interval);
    }

    /** Les endroits où des passants se tiennent, même loin de tout chemin. */
    private List<Place> placesIn(World world) {
        return census.all().stream()
                .flatMap(npc -> npc.behavior().post() != null ? Stream.of(npc.behavior().post())
                        : npc.behavior().schedule().values().stream().map(plan.places()::get))
                .filter(place -> place != null && place.world().equals(world.getName()))
                .toList();
    }

    public void stop() {
        clear();
        letWalk(false);
    }

    private void clear() {
        if (looking != null) {
            looking.cancel();
            looking = null;
        }
        districts.values().forEach(District::clear);
        districts.clear();
    }

    private void retouch(String id) {
        Presence presence = present.get(id);
        if (presence != null) {
            cues.putIfAbsent(id, presence.citizen().position());
            presence.district().dismiss(presence.citizen());
        }
    }

    private void look() {
        long start = System.nanoTime();
        int now = Bukkit.getCurrentTick();
        if (outdated) {
            rebuild();
        }
        retouched.forEach(this::retouch);
        retouched.clear();
        frozen = 1000 / Math.max(1, Bukkit.getAverageTickTime()) < settings.npcs().minTps();
        for (District district : districts.values()) {
            district.look(now);
        }
        cues.clear();
        regulars.clear();
        letWalk(!present.isEmpty());
        meter.add(System.nanoTime() - start);
        meter.roll(now);
    }

    /** Regarde dès le tick suivant : quelqu'un arrive, et les passants doivent apparaître avec le décor. */
    public void hurry() {
        if (!hurried) {
            hurried = true;
            Bukkit.getScheduler().runTask(plugin, () -> {
                hurried = false;
                look();
            });
        }
    }

    private void letWalk(boolean needed) {
        if (needed && walking == null) {
            walking = Bukkit.getScheduler().runTaskTimer(plugin, this::step, STEP, STEP);
        } else if (!needed && walking != null) {
            walking.cancel();
            walking = null;
        }
    }

    private void step() {
        long start = System.nanoTime();
        int now = Bukkit.getCurrentTick();
        boolean listening = ++steps % LISTENING == 0;
        for (District district : districts.values()) {
            district.step(now, frozen, listening);
        }
        meter.add(System.nanoTime() - start);
    }

    public void forget(Player player) {
        districts.values().forEach(district -> district.forget(player));
    }

    /** Un joueur vient d'être téléporté loin de là où il était. */
    public void land(Player player) {
        districts.values().forEach(district -> district.land(player));
        hurry();
    }

    /** Un passant a changé : s'il est en ville, il y reprend aussitôt tel qu'il est désormais. */
    public void refresh(NpcDefinition npc) {
        if (present.containsKey(npc.id())) {
            retouched.add(npc.id());
            hurry();
        }
    }

    /** Le staff vient de poster ce passant quelque part : il y est aussitôt, même sous ses yeux. */
    public void summon(NpcDefinition npc) {
        refresh(npc);
        if (npc.behavior().post() != null) {
            cues.put(npc.id(), npc.behavior().post());
            hurry();
        }
    }

    public boolean isCitizen(int entityId) {
        return byEntityId.containsKey(entityId);
    }

    /** Un joueur s'adresse à un passant. */
    public void address(Player player, int entityId) {
        Presence presence = byEntityId.get(entityId);
        if (presence != null) {
            presence.district().address(player, presence.citizen(), Bukkit.getCurrentTick());
        }
    }

    public Stats stats() {
        return new Stats(present.size(), census.all().size(),
                districts.values().stream().mapToInt(District::visitorCount).sum(), meter.millisecondsPerTick(), frozen);
    }

    void arrived(Citizen citizen, District district) {
        Presence presence = new Presence(citizen, district);
        present.put(citizen.npc().id(), presence);
        byEntityId.put(citizen.entityId(), presence);
    }

    void left(Citizen citizen) {
        present.remove(citizen.npc().id());
        byEntityId.remove(citizen.entityId());
    }

    boolean hasRoom() {
        return present.size() < settings.npcs().maxActive();
    }

    Collection<NpcDefinition> absent() {
        return census.all().stream().filter(npc -> !present.containsKey(npc.id())).toList();
    }

    /** L'endroit où ce passant reprend sous les yeux de tous ; null s'il doit entrer en scène discrètement. */
    @Nullable Place cue(NpcDefinition npc, World world) {
        Place cue = cues.get(npc.id());
        return cue != null && cue.world().equals(world.getName()) ? cue : null;
    }

    Roleplay roleplay() {
        return roleplay;
    }

    boolean isRegular(Player player) {
        return regulars.contains(player.getUniqueId());
    }

    /** Le lieu où ce passant doit se trouver à cette heure ; null s'il est libre d'aller où il veut. */
    @Nullable Place appointment(NpcDefinition npc, World world) {
        Behavior behavior = npc.behavior();
        if (behavior.post() != null) {
            return behavior.post();
        }
        String place = behavior.placeAt(Behavior.timeOfDay(world.getTime()));
        return place == null ? null : plan.places().get(place);
    }

    @Nullable Place home(NpcDefinition npc) {
        return npc.home() == null ? null : plan.places().get(npc.home());
    }

    /** Vrai s'il n'a pas de lieu à lui : il apparaît n'importe où sur les chemins. */
    boolean strolls(NpcDefinition npc) {
        return npc.behavior().post() == null && npc.behavior().schedule().isEmpty();
    }

    /** Faux s'il doit rester là où il apparaît. */
    boolean walks(NpcDefinition npc) {
        Behavior.Mode mode = npc.behavior().mode() == null ? settings.movement().mode() : npc.behavior().mode();
        return mode != Behavior.Mode.STATIC;
    }

    Skin skin(NpcDefinition npc) {
        return skins.apply(npc);
    }

    Settings settings() {
        return settings;
    }

    Gossip gossip() {
        return gossip;
    }

    RandomGenerator random() {
        return random;
    }
}
