package fr.drvm.cityalive.city;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

import fr.drvm.cityalive.path.PathNetwork;
import fr.drvm.cityalive.storage.Vault;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.Nullable;

/** Les zones, les lieux et les chemins. Les deux premiers sont dans zones.yml, les chemins dans data/paths.json. */
public final class CityPlan {

    private static final String FILE = "zones.yml";
    private static final String PATHS = "data/paths.json";

    private record SavedPaths(Map<String, PathNetwork.Data> worlds) {
    }

    private final Vault vault;
    private final Map<String, Zone> zones = new TreeMap<>();
    private final Map<String, Place> places = new TreeMap<>();
    private final Map<String, PathNetwork.Data> beforeLastChange = new HashMap<>();
    private final Map<String, PathNetwork> networks = new HashMap<>();

    public CityPlan(Vault vault) {
        this.vault = vault;
    }

    /** @param written contenu de zones.yml, vide s'il n'existe pas encore */
    public void load(YamlConfiguration written) throws InvalidConfigurationException {
        Map<String, Zone> readZones = new TreeMap<>();
        Map<String, Place> readPlaces = new TreeMap<>();
        for (String name : names(written, "zones")) {
            readZones.put(name, zone(section(written, "zones." + name)));
        }
        for (String name : names(written, "places")) {
            readPlaces.put(name, place(section(written, "places." + name)));
        }
        zones.clear();
        zones.putAll(readZones);
        places.clear();
        places.putAll(readPlaces);
        SavedPaths saved = networks.isEmpty() ? vault.read(PATHS, SavedPaths.class) : null;
        if (saved != null) {
            saved.worlds().forEach((world, data) -> networks.put(world, PathNetwork.of(data)));
        }
        networks.keySet().forEach(this::openPaths);
    }

    private static Collection<String> names(ConfigurationSection written, String key) {
        ConfigurationSection section = written.getConfigurationSection(key);
        return section == null ? Collections.emptySet() : section.getKeys(false);
    }

    private static ConfigurationSection section(YamlConfiguration written, String key) throws InvalidConfigurationException {
        ConfigurationSection section = written.getConfigurationSection(key);
        if (section == null || !section.isString("world")) {
            throw new InvalidConfigurationException(FILE + " : « " + key + " » doit au moins avoir un « world »");
        }
        return section;
    }

    private static Zone zone(ConfigurationSection written) {
        Zone zone = Zone.between(written.getString("world", ""), written.getInt("min-x"), written.getInt("min-z"),
                written.getInt("max-x"), written.getInt("max-z"));
        return written.contains("min-y") || written.contains("max-y")
                ? zone.withHeight(written.getInt("min-y", -2048), written.getInt("max-y", 2048)) : zone;
    }

    public static Place place(ConfigurationSection written) {
        return new Place(written.getString("world", ""), written.getDouble("x"), written.getDouble("y"),
                written.getDouble("z"), (float) written.getDouble("yaw"));
    }

    public static void write(ConfigurationSection section, Place place) {
        section.set("world", place.world());
        section.set("x", place.x());
        section.set("y", place.y());
        section.set("z", place.z());
        section.set("yaw", (double) place.yaw());
    }

    private void save() {
        YamlConfiguration file = new YamlConfiguration();
        zones.forEach((name, zone) -> {
            ConfigurationSection section = file.createSection("zones." + name);
            section.set("world", zone.world());
            section.set("min-x", zone.minX());
            section.set("min-z", zone.minZ());
            section.set("max-x", zone.maxX());
            section.set("max-z", zone.maxZ());
            section.set("min-y", zone.minY());
            section.set("max-y", zone.maxY());
        });
        places.forEach((name, place) -> write(file.createSection("places." + name), place));
        vault.writeText(FILE, file.saveToString());
    }

    public void savePaths() {
        Map<String, PathNetwork.Data> worlds = new TreeMap<>();
        networks.forEach((world, network) -> {
            if (!network.isEmpty()) {
                worlds.put(world, network.data());
            }
        });
        vault.write(PATHS, new SavedPaths(worlds));
    }

    public Map<String, Zone> zones() {
        return Collections.unmodifiableMap(zones);
    }

    public Map<String, Place> places() {
        return Collections.unmodifiableMap(places);
    }

    public void setZone(String name, Zone zone) {
        zones.put(name, zone);
        zonesChanged();
    }

    public boolean removeZone(String name) {
        boolean removed = zones.remove(name) != null;
        if (removed) {
            zonesChanged();
        }
        return removed;
    }

    private void zonesChanged() {
        networks.keySet().forEach(this::openPaths);
        save();
    }

    public void setPlace(String name, Place place) {
        places.put(name, place);
        save();
    }

    public boolean removePlace(String name) {
        boolean removed = places.remove(name) != null;
        if (removed) {
            save();
        }
        return removed;
    }

    /** Sans aucune zone, toute la ville est ouverte. */
    public boolean allows(String world, double x, double y, double z) {
        return zones.isEmpty()
                || zones.values().stream().anyMatch(zone -> zone.world().equals(world) && zone.contains(x, y, z));
    }

    public Map<String, PathNetwork> networks() {
        return Collections.unmodifiableMap(networks);
    }

    public @Nullable PathNetwork network(String world) {
        return networks.get(world);
    }

    /** Modifie les chemins d'un monde, en gardant leur état d'avant. */
    public void changePaths(String world, Consumer<PathNetwork> change) {
        PathNetwork network = networks.computeIfAbsent(world, _ -> new PathNetwork());
        beforeLastChange.put(world, network.data());
        change.accept(network);
        openPaths(world);
        savePaths();
    }

    /**
     * Annule la dernière modification des chemins d'un monde.
     *
     * @return faux s'il n'y a rien à annuler
     */
    public boolean undoPaths(String world) {
        PathNetwork.Data before = beforeLastChange.remove(world);
        if (before == null) {
            return false;
        }
        networks.put(world, PathNetwork.of(before));
        openPaths(world);
        savePaths();
        return true;
    }

    private void openPaths(String world) {
        networks.get(world).openWhere(point -> allows(world, point.x(), point.y(), point.z()));
    }
}
