package fr.drvm.cityalive.skin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;

import fr.drvm.cityalive.npc.Census;
import fr.drvm.cityalive.npc.NpcDefinition;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/** Habille les passants avec les skins de SkinsRestorer, ou ceux de Minecraft s'il n'est pas là. */
public final class Wardrobe {

    public static final String SKINS_RESTORER = "SkinsRestorer";

    private final Plugin plugin;
    private final ComponentLogger logger;
    private final Census census;
    private final RandomGenerator random;
    /** Appelé avec un passant qui vient de changer d'apparence. */
    private final Consumer<NpcDefinition> onChange;
    private final @Nullable SkinSource source;
    private final Map<String, Skin> known = new HashMap<>();
    private final Set<String> searching = new HashSet<>();

    public Wardrobe(Plugin plugin, Census census, RandomGenerator random, Consumer<NpcDefinition> onChange) {
        this.plugin = plugin;
        this.logger = plugin.getComponentLogger();
        this.census = census;
        this.random = random;
        this.onChange = onChange;
        this.source = open();
    }

    private @Nullable SkinSource open() {
        if (!Bukkit.getPluginManager().isPluginEnabled(SKINS_RESTORER)) {
            return null;
        }
        try {
            return new SkinsRestorerSkins();
        } catch (LinkageError | IllegalStateException e) {
            logger.warn("SkinsRestorer est installé mais ne répond pas : les passants portent les skins de Minecraft.", e);
            return null;
        }
    }

    public boolean isConnected() {
        return source != null;
    }

    /** Le skin d'un passant ; celui de Minecraft en attendant le sien. */
    public Skin of(NpcDefinition npc) {
        Skin skin = npc.skin() == null ? null : known.get(npc.skin());
        return skin == null ? Skin.Basic.of(npc.id()) : skin;
    }

    /** Donne un skin de la liste à ceux qui n'en ont pas, et le leur garde, puis va chercher ce qui manque. */
    public void dress(Collection<NpcDefinition> npcs, List<String> pool) {
        if (source == null) {
            return;
        }
        List<NpcDefinition> dressed = new ArrayList<>();
        for (NpcDefinition npc : npcs) {
            if (npc.skin() == null && !pool.isEmpty()) {
                dressed.add(npc.withSkin(pool.get(random.nextInt(pool.size()))));
            }
        }
        if (!dressed.isEmpty()) {
            census.putAll(dressed);
        }
        npcs.stream().map(npc -> census.get(npc.id())).filter(Objects::nonNull).map(NpcDefinition::skin)
                .filter(Objects::nonNull).distinct().forEach(name -> fetch(name, _ -> { }));
    }

    /** @param result reçoit vrai si le skin existe ; appelé sur le fil du serveur */
    public void fetch(String name, Consumer<Boolean> result) {
        if (source == null || known.containsKey(name)) {
            result.accept(source != null);
            return;
        }
        search(source, name, result);
    }

    private void search(SkinSource skins, String name, Consumer<Boolean> result) {
        if (!searching.add(name)) {
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Skin found = null;
            try {
                found = skins.find(name).orElse(null);
            } catch (Exception | LinkageError e) {
                logger.warn("Le skin « {} » n'a pas pu être lu dans SkinsRestorer : {}", name, e.toString());
            }
            Skin skin = found;
            if (plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> receive(name, skin, result));
            }
        });
    }

    private void receive(String name, @Nullable Skin skin, Consumer<Boolean> result) {
        searching.remove(name);
        if (skin != null && !skin.equals(known.put(name, skin))) {
            List.copyOf(census.all()).stream().filter(npc -> name.equals(npc.skin())).forEach(onChange);
        }
        result.accept(skin != null);
    }

    /** Au rechargement : un skin modifié dans SkinsRestorer est relu. En attendant, chacun garde le sien. */
    public void reread() {
        SkinSource skins = source;
        if (skins != null) {
            known.keySet().retainAll(census.all().stream().map(NpcDefinition::skin).toList());
            List.copyOf(known.keySet()).forEach(name -> search(skins, name, _ -> { }));
        }
    }
}
