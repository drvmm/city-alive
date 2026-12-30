package fr.drvm.cityalive.command;

import java.io.IOException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.drvm.cityalive.CityAlive;
import fr.drvm.cityalive.city.Place;
import fr.drvm.cityalive.city.Zone;
import fr.drvm.cityalive.config.Messages;
import fr.drvm.cityalive.npc.Behavior;
import fr.drvm.cityalive.npc.Crowd;
import fr.drvm.cityalive.npc.NpcDefinition;
import fr.drvm.cityalive.path.PathLink;
import fr.drvm.cityalive.path.PathNetwork;
import fr.drvm.cityalive.path.PathRecorder;
import fr.drvm.cityalive.path.PathPoint;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.position.ColumnBlockPosition;
import io.papermc.paper.command.brigadier.argument.resolvers.ColumnBlockPositionResolver;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Location;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** {@code /cityalive} (ou {@code /city}) : prépare la ville et ses habitants. */
public final class CityCommand {

    /** À cette distance d'une rue, on parle de celle-ci. */
    private static final double STREET_REACH = 3;
    private static final int LARGEST_CROWD = 200;
    private static final List<String> HOURS = List.of("6:00", "8:00", "12:00", "14:00", "18:00", "21:00");

    private final CityAlive plugin;

    public CityCommand(CityAlive plugin) {
        this.plugin = plugin;
    }

    /** @param others les autres commandes du plugin, pour l'aide */
    public void register(Commands commands, List<LiteralCommandNode<CommandSourceStack>> others) {
        LiteralArgumentBuilder<CommandSourceStack> city = Commands.literal("cityalive")
                .requires(source -> source.getSender().hasPermission("cityalive.admin"))
                .then(npc())
                .then(path())
                .then(zone())
                .then(place())
                .then(Commands.literal("stats").executes(this::stats))
                .then(Commands.literal("reload").executes(this::reload));
        Help help = new Help(plugin, city.getArguments(), others);
        commands.register(city.executes(help::summary).then(help.build()).build(), "Prépare la ville et ses habitants", List.of("city"));
    }

    // Habitants

    private LiteralArgumentBuilder<CommandSourceStack> npc() {
        return Commands.literal("npc")
                .then(Commands.literal("create").then(Commands.argument("name", StringArgumentType.greedyString())
                        .executes(context -> createNpc(context, StringArgumentType.getString(context, "name").strip()))))
                .then(Commands.literal("populate").then(Commands.argument("count", IntegerArgumentType.integer(1, LARGEST_CROWD))
                        .executes(this::populate)))
                .then(Commands.literal("remove").then(npcId().executes(context -> {
                    NpcDefinition npc = npc(context);
                    if (npc != null) {
                        plugin.crowd().refresh(npc);
                        plugin.census().remove(npc.id());
                        reply(context, "npc.removed", name(npc));
                    }
                    return Command.SINGLE_SUCCESS;
                })))
                .then(Commands.literal("skin").then(npcId().then(Commands.argument("skin", StringArgumentType.greedyString())
                        .executes(this::skin))))
                .then(Commands.literal("here").requires(CityCommand::isPlayer).then(npcId().executes(context ->
                        change(context, "npc.stays", npc -> npc.withBehavior(Behavior.standingAt(here(context)))))))
                .then(Commands.literal("walk").then(npcId().executes(context ->
                        change(context, "npc.walks", npc -> npc.withBehavior(Behavior.strolling())))))
                .then(Commands.literal("home").then(npcId().then(placeName().executes(context -> {
                    String place = knownPlace(context);
                    return place == null ? 0 : change(context, "npc.lives", npc -> npc.withHome(place));
                }))))
                .then(Commands.literal("schedule").then(npcId()
                        .then(hour().then(placeName().executes(this::schedule)))))
                .then(Commands.literal("list").executes(this::listNpcs));
    }

    private int createNpc(CommandContext<CommandSourceStack> context, String name) {
        NpcDefinition npc = new NpcDefinition(plugin.census().idFor(name), name, null, null, Behavior.strolling());
        plugin.census().put(npc);
        plugin.wardrobe().dress(List.of(npc), plugin.settings().skinPool());
        reply(context, "npc.created", name(npc), Messages.tag("id", npc.id()));
        warnWithoutPaths(context);
        return Command.SINGLE_SUCCESS;
    }

    /** Peuple la ville d'un coup, avec les prénoms de messages.yml. */
    private int populate(CommandContext<CommandSourceStack> context) {
        int count = IntegerArgumentType.getInteger(context, "count");
        List<String> names = new ArrayList<>(plugin.messages().list("npc.names"));
        Set<String> taken = plugin.census().all().stream().map(NpcDefinition::name).collect(Collectors.toSet());
        names.removeIf(taken::contains);
        Collections.shuffle(names);
        List<NpcDefinition> created = new ArrayList<>();
        for (String name : names.subList(0, Math.min(count, names.size()))) {
            created.add(new NpcDefinition(plugin.census().idFor(name), name, null, null, Behavior.strolling()));
        }
        plugin.census().putAll(created);
        plugin.wardrobe().dress(created, plugin.settings().skinPool());
        reply(context, created.size() < count ? "npc.populated-less" : "npc.populated", Messages.tag("count", created.size()));
        warnWithoutPaths(context);
        return created.size();
    }

    private void warnWithoutPaths(CommandContext<CommandSourceStack> context) {
        if (plugin.plan().networks().values().stream().allMatch(PathNetwork::isEmpty)) {
            reply(context, "npc.no-path");
        }
    }

    private int skin(CommandContext<CommandSourceStack> context) {
        NpcDefinition npc = npc(context);
        if (npc == null) {
            return 0;
        }
        if (!plugin.wardrobe().isConnected()) {
            reply(context, "npc.no-skins-restorer");
            return 0;
        }
        String skin = StringArgumentType.getString(context, "skin").strip();
        plugin.wardrobe().fetch(skin, found -> {
            NpcDefinition current = plugin.census().get(npc.id());
            if (found && current != null) {
                plugin.census().put(current.withSkin(skin));
                plugin.crowd().refresh(npc);
            }
            reply(context, found ? "npc.dressed" : "npc.unknown-skin", name(npc), Messages.tag("skin", skin));
        });
        return Command.SINGLE_SUCCESS;
    }

    private int schedule(CommandContext<CommandSourceStack> context) {
        String place = knownPlace(context);
        if (place == null) {
            return 0;
        }
        String written = context.getArgument("hour", Key.class).asMinimalString();
        LocalTime time = Behavior.parseTime(written);
        if (time == null) {
            return reply(context, "npc.unknown-hour", Messages.tag("time", written));
        }
        return change(context, "npc.scheduled", npc -> npc.withBehavior(npc.behavior().with(time, place)),
                Messages.tag("time", time), Messages.tag("place", place));
    }

    private int listNpcs(CommandContext<CommandSourceStack> context) {
        Collection<NpcDefinition> all = plugin.census().all();
        reply(context, all.isEmpty() ? "npc.none" : "npc.list", Messages.tag("count", all.size()));
        for (NpcDefinition npc : all) {
            context.getSource().getSender().sendMessage(plugin.messages().get("npc.line", name(npc), Messages.tag("id", npc.id()),
                    Messages.tag("skin", npc.skin() == null ? "-" : npc.skin())));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int change(CommandContext<CommandSourceStack> context, String message, Function<NpcDefinition, NpcDefinition> change,
            TagResolver... tags) {
        NpcDefinition npc = npc(context);
        if (npc == null) {
            return 0;
        }
        NpcDefinition changed = change.apply(npc);
        plugin.census().put(changed);
        plugin.crowd().summon(changed);
        reply(context, message, TagResolver.resolver(tags), name(npc));
        return Command.SINGLE_SUCCESS;
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> npcId() {
        return named("npc", () -> plugin.census().all().stream().map(NpcDefinition::id).toList());
    }

    private @Nullable NpcDefinition npc(CommandContext<CommandSourceStack> context) {
        String id = StringArgumentType.getString(context, "npc");
        NpcDefinition npc = plugin.census().get(id);
        if (npc == null) {
            reply(context, "npc.unknown", Messages.tag("id", id));
        }
        return npc;
    }

    private static TagResolver name(NpcDefinition npc) {
        return Messages.tag("name", npc.name());
    }

    // Chemins

    private LiteralArgumentBuilder<CommandSourceStack> path() {
        return Commands.literal("path").requires(CityCommand::isPlayer)
                .then(Commands.literal("record").executes(context ->
                        reply(context, plugin.recorder().start(player(context)) ? "path.recording" : "path.already-recording")))
                .then(Commands.literal("stop").executes(context -> {
                    PathRecorder.Outcome outcome = plugin.recorder().stop(player(context));
                    if (outcome != PathRecorder.Outcome.KEPT) {
                        return reply(context, outcome == PathRecorder.Outcome.IDLE ? "path.not-recording" : "path.empty");
                    }
                    PathNetwork network = plugin.plan().network(player(context).getWorld().getName());
                    return reply(context, "path.recorded",
                            Messages.tag("length", network == null ? 0 : Math.round(network.length())),
                            Messages.tag("crossroads", network == null ? 0 : network.crossroads()));
                }))
                .then(Commands.literal("undo").executes(context -> {
                    boolean undone = plugin.plan().undoPaths(player(context).getWorld().getName());
                    if (undone) {
                        plugin.crowd().restart();
                    }
                    return reply(context, undone ? "path.undone" : "path.nothing-to-undo");
                }))
                .then(Commands.literal("remove").executes(context ->
                        changeStreet(context, "path.removed", PathNetwork::remove)))
                .then(Commands.literal("weight").then(Commands.argument("weight", IntegerArgumentType.integer(1, 10))
                        .executes(context -> {
                            int weight = IntegerArgumentType.getInteger(context, "weight");
                            return changeStreet(context, "path.weighed", (network, street) -> network.weigh(street, weight));
                        })))
                .then(Commands.literal("show").executes(context ->
                        reply(context, plugin.recorder().toggleView(player(context)) ? "path.shown" : "path.hidden")));
    }

    @FunctionalInterface
    private interface StreetChange {
        void apply(PathNetwork network, Set<PathLink> street);
    }

    private int changeStreet(CommandContext<CommandSourceStack> context, String message, StreetChange change) {
        Location feet = player(context).getLocation();
        String world = feet.getWorld().getName();
        PathNetwork network = plugin.plan().network(world);
        Set<PathLink> street = network == null ? Set.of()
                : network.street(new PathPoint(feet.getX(), feet.getY(), feet.getZ(), 0), STREET_REACH);
        if (street.isEmpty()) {
            return reply(context, "path.none-nearby");
        }
        plugin.plan().changePaths(world, changed -> change.apply(changed, street));
        plugin.crowd().restart();
        return reply(context, message, Messages.tag("length", Math.round(street.stream().mapToDouble(PathLink::length).sum())));
    }

    // Zones

    private LiteralArgumentBuilder<CommandSourceStack> zone() {
        return Commands.literal("zone")
                .then(Commands.literal("add").then(Commands.argument("zone", StringArgumentType.word())
                        .then(Commands.argument("from", ArgumentTypes.columnBlockPosition())
                                .then(Commands.argument("to", ArgumentTypes.columnBlockPosition()).executes(this::addZone)))))
                .then(Commands.literal("height").then(zoneName()
                        .then(Commands.argument("lowest", IntegerArgumentType.integer())
                                .then(Commands.argument("highest", IntegerArgumentType.integer()).executes(this::zoneHeight)))))
                .then(Commands.literal("remove").then(zoneName().executes(context -> {
                    String name = StringArgumentType.getString(context, "zone");
                    if (!plugin.plan().removeZone(name)) {
                        return reply(context, "zone.unknown", Messages.tag("zone", name));
                    }
                    plugin.crowd().restart();
                    return reply(context, "zone.removed", Messages.tag("zone", name));
                })))
                .then(Commands.literal("list").executes(context -> {
                    reply(context, plugin.plan().zones().isEmpty() ? "zone.none" : "zone.list");
                    plugin.plan().zones().forEach((name, zone) -> context.getSource().getSender().sendMessage(
                            plugin.messages().get("zone.line", Messages.tag("zone", name), Messages.tag("world", zone.world()),
                                    Messages.tag("from", zone.minX() + " " + zone.minZ()),
                                    Messages.tag("to", zone.maxX() + " " + zone.maxZ()))));
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private int addZone(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "zone").toLowerCase(Locale.ROOT);
        ColumnBlockPosition from = context.getArgument("from", ColumnBlockPositionResolver.class).resolve(context.getSource());
        ColumnBlockPosition to = context.getArgument("to", ColumnBlockPositionResolver.class).resolve(context.getSource());
        String world = context.getSource().getLocation().getWorld().getName();
        plugin.plan().setZone(name, Zone.between(world, from.blockX(), from.blockZ(), to.blockX(), to.blockZ()));
        plugin.crowd().restart();
        return reply(context, "zone.added", Messages.tag("zone", name));
    }

    private int zoneHeight(CommandContext<CommandSourceStack> context) {
        String name = StringArgumentType.getString(context, "zone");
        Zone zone = plugin.plan().zones().get(name);
        if (zone == null) {
            return reply(context, "zone.unknown", Messages.tag("zone", name));
        }
        plugin.plan().setZone(name, zone.withHeight(IntegerArgumentType.getInteger(context, "lowest"),
                IntegerArgumentType.getInteger(context, "highest")));
        plugin.crowd().restart();
        return reply(context, "zone.added", Messages.tag("zone", name));
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> zoneName() {
        return named("zone", () -> plugin.plan().zones().keySet());
    }

    // Lieux

    private LiteralArgumentBuilder<CommandSourceStack> place() {
        return Commands.literal("place")
                .then(Commands.literal("add").requires(CityCommand::isPlayer)
                        .then(Commands.argument("place", StringArgumentType.word()).executes(context -> {
                            String name = StringArgumentType.getString(context, "place").toLowerCase(Locale.ROOT);
                            plugin.plan().setPlace(name, here(context));
                            plugin.crowd().restart();
                            return reply(context, "place.added", Messages.tag("place", name));
                        })))
                .then(Commands.literal("remove").then(placeName().executes(context -> {
                    String name = StringArgumentType.getString(context, "place");
                    if (!plugin.plan().removePlace(name)) {
                        return reply(context, "place.unknown", Messages.tag("place", name));
                    }
                    plugin.crowd().restart();
                    return reply(context, "place.removed", Messages.tag("place", name));
                })))
                .then(Commands.literal("list").executes(context -> reply(context,
                        plugin.plan().places().isEmpty() ? "place.none" : "place.list",
                        Messages.tag("places", String.join(", ", plugin.plan().places().keySet())))));
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> placeName() {
        return named("place", () -> plugin.plan().places().keySet());
    }

    private @Nullable String knownPlace(CommandContext<CommandSourceStack> context) {
        String name = StringArgumentType.getString(context, "place");
        if (plugin.plan().places().containsKey(name)) {
            return name;
        }
        reply(context, "place.unknown", Messages.tag("place", name));
        return null;
    }

    // Suivi

    private int stats(CommandContext<CommandSourceStack> context) {
        Crowd.Stats stats = plugin.crowd().stats();
        reply(context, "stats.crowd", Messages.tag("present", stats.present()), Messages.tag("registered", stats.registered()),
                Messages.tag("visitors", stats.visitors()));
        reply(context, "stats.cost", Messages.tag("time", String.format(Locale.ROOT, "%.3f", stats.milliseconds())));
        if (stats.frozen()) {
            reply(context, "stats.frozen");
        }
        if (context.getSource().getSender() instanceof Player player && !plugin.roleplay().includes(player)) {
            reply(context, "stats.unseen");
        }
        plugin.messages().send(context.getSource().getSender(), plugin.describeLinks());
        return Command.SINGLE_SUCCESS;
    }

    private int reload(CommandContext<CommandSourceStack> context) {
        try {
            plugin.reload();
            return reply(context, "reload.done");
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getComponentLogger().warn("Rechargement annulé : {}", e.getMessage());
            return reply(context, "reload.failed", Messages.tag("error", String.valueOf(e.getMessage()).lines().findFirst().orElse("")));
        }
    }

    // Communs

    private static RequiredArgumentBuilder<CommandSourceStack, String> named(String argument, Supplier<Collection<String>> names) {
        return Commands.argument(argument, StringArgumentType.word()).suggests((_, suggestions) -> {
            names.get().stream().filter(name -> name.startsWith(suggestions.getRemainingLowerCase())).forEach(suggestions::suggest);
            return suggestions.buildFuture();
        });
    }

    /** Une clé est le seul argument de Minecraft qui accepte « 8:30 » sans guillemets. */
    private static RequiredArgumentBuilder<CommandSourceStack, Key> hour() {
        return Commands.argument("hour", ArgumentTypes.key()).suggests((_, suggestions) -> {
            HOURS.stream().filter(hour -> hour.startsWith(suggestions.getRemaining())).forEach(suggestions::suggest);
            return suggestions.buildFuture();
        });
    }

    private static boolean isPlayer(CommandSourceStack source) {
        return source.getExecutor() instanceof Player;
    }

    private static Player player(CommandContext<CommandSourceStack> context) {
        return (Player) Objects.requireNonNull(context.getSource().getExecutor());
    }

    private static Place here(CommandContext<CommandSourceStack> context) {
        return Place.of(player(context).getLocation());
    }

    private int reply(CommandContext<CommandSourceStack> context, String key, TagResolver... tags) {
        plugin.messages().send(context.getSource().getSender(), key, tags);
        return Command.SINGLE_SUCCESS;
    }
}
