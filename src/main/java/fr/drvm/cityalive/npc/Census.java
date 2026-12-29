package fr.drvm.cityalive.npc;

import java.text.Normalizer;
import java.time.LocalTime;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import fr.drvm.cityalive.city.CityPlan;
import fr.drvm.cityalive.storage.Vault;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.Nullable;

/** Le registre des passants, dans npcs.yml. */
public final class Census {

    private static final String FILE = "npcs.yml";

    private final Vault vault;
    private final Map<String, NpcDefinition> npcs = new LinkedHashMap<>();

    public Census(Vault vault) {
        this.vault = vault;
    }

    /** @param written contenu de npcs.yml, vide s'il n'existe pas encore */
    public void load(YamlConfiguration written) throws InvalidConfigurationException {
        Map<String, NpcDefinition> read = new LinkedHashMap<>();
        for (String id : written.getKeys(false)) {
            ConfigurationSection section = written.getConfigurationSection(id);
            if (section == null) {
                throw new InvalidConfigurationException(FILE + " : « " + id + " » n'a pas de contenu");
            }
            read.put(id, new NpcDefinition(id, section.getString("name", id), section.getString("skin"),
                    section.getString("home"), behavior(id, section)));
        }
        npcs.clear();
        npcs.putAll(read);
    }

    private static Behavior behavior(String id, ConfigurationSection written) throws InvalidConfigurationException {
        ConfigurationSection post = written.getConfigurationSection("post");
        if (post != null) {
            return Behavior.standingAt(CityPlan.place(post));
        }
        ConfigurationSection schedule = written.getConfigurationSection("schedule");
        if (schedule != null) {
            NavigableMap<LocalTime, String> times = new TreeMap<>();
            for (String time : schedule.getKeys(false)) {
                LocalTime hour = time(time);
                if (hour == null) {
                    throw new InvalidConfigurationException(
                            FILE + " : « " + time + " » n'est pas une heure comme 08:30, chez " + id);
                }
                times.put(hour, schedule.getString(time, ""));
            }
            return new Behavior(Behavior.Mode.SCHEDULE, null, times);
        }
        return "random".equals(written.getString("behavior")) ? Behavior.strolling() : Behavior.DEFAULT;
    }

    /** Sans guillemets, YAML lit 10:30 comme un nombre de minutes : 630. */
    static @Nullable LocalTime time(String key) {
        int minutes = key.matches("\\d{2,4}") ? Integer.parseInt(key) : 0;
        return minutes >= 60 && minutes < 24 * 60 ? LocalTime.of(minutes / 60, minutes % 60) : Behavior.parseTime(key);
    }

    private void save() {
        YamlConfiguration file = new YamlConfiguration();
        npcs.values().forEach(npc -> {
            ConfigurationSection section = file.createSection(npc.id());
            section.set("name", npc.name());
            section.set("skin", npc.skin());
            section.set("home", npc.home());
            Behavior behavior = npc.behavior();
            if (behavior.post() != null) {
                CityPlan.write(section.createSection("post"), behavior.post());
            } else if (!behavior.schedule().isEmpty()) {
                ConfigurationSection schedule = section.createSection("schedule");
                behavior.schedule().forEach((time, place) -> schedule.set(time.toString(), place));
            } else if (behavior.mode() == Behavior.Mode.RANDOM) {
                section.set("behavior", "random");
            }
        });
        vault.writeText(FILE, file.saveToString());
    }

    public Collection<NpcDefinition> all() {
        return Collections.unmodifiableCollection(npcs.values());
    }

    public @Nullable NpcDefinition get(String id) {
        return npcs.get(id);
    }

    public void put(NpcDefinition npc) {
        putAll(Collections.singleton(npc));
    }

    public void putAll(Collection<NpcDefinition> changed) {
        changed.forEach(npc -> npcs.put(npc.id(), npc));
        save();
    }

    public boolean remove(String id) {
        boolean removed = npcs.remove(id) != null;
        if (removed) {
            save();
        }
        return removed;
    }

    /** Un identifiant libre, facile à taper : « Hélène du port » devient helene-du-port. */
    public String idFor(String name) {
        String plain = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        String base = plain.isEmpty() ? "npc" : plain;
        String id = base;
        for (int i = 2; npcs.containsKey(id); i++) {
            id = base + "-" + i;
        }
        return id;
    }
}
