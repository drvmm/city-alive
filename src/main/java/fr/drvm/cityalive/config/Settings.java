package fr.drvm.cityalive.config;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import fr.drvm.cityalive.npc.Behavior;
import fr.drvm.cityalive.rumor.RumorSource;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

/** Contenu de config.yml, relu en entier à chaque rechargement. */
public record Settings(
        String language,
        Npcs npcs,
        Movement movement,
        List<String> skinPool,
        Bubbles bubbles,
        Rumors rumors,
        Shops shops,
        Players players,
        Integrations integrations,
        Approval approval
) {

    /** @param discreet vrai si personne ne doit voir un passant apparaître ni disparaître */
    public record Npcs(
            boolean discreet,
            int spawnDistance,
            int despawnDistance,
            int walkDistance,
            int maxActive,
            int maxPerPlayer,
            int checkInterval,
            double minTps,
            boolean collision,
            boolean showNames,
            boolean shownByDefault
    ) {
    }

    /** @param speed en blocs par tick */
    public record Movement(
            Behavior.Mode mode,
            double speed,
            double speedVariation,
            double lateralOffset,
            double pauseChance,
            Range pauseSeconds,
            double uTurnChance,
            boolean emptyAtNight
    ) {
    }

    public record Bubbles(
            boolean beside,
            int distance,
            int lineWidth,
            float size,
            TextColor background,
            TextColor text
    ) {
    }

    public record Rumors(
            int teaserDistance,
            double teaserSeconds,
            int cooldownSeconds,
            Range delayMinutes,
            double lifetimeDays,
            double chatChance,
            int maxLength,
            List<String> forbiddenWords,
            boolean fromStaff
    ) {
    }

    public record Shops(
            boolean enabled,
            boolean newShop,
            boolean outOfStock,
            boolean priceDrop,
            double minPriceDrop,
            double hoursBetween
    ) {
    }

    public record Players(boolean enabled, int price, Material currency, int maxPerDay) {
    }

    /** Vrai pour s'en servir dans les dialogues, si le plugin est installé. */
    public record Integrations(boolean armorPlus, boolean shopkeeperUnifier) {
    }

    public record Approval(Map<RumorSource, Boolean> required, boolean alert, double expireDays) {

        public boolean requiredFor(RumorSource source) {
            return required.getOrDefault(source, true);
        }
    }

    /** @param warnings reçoit une phrase par valeur illisible, remplacée par celle d'origine */
    public static Settings load(FileConfiguration config, Consumer<String> warnings) {
        Reader read = new Reader(config, warnings);
        int spawnDistance = read.integer("npcs.spawn-distance", 8, 128);
        Map<RumorSource, Boolean> approval = new EnumMap<>(RumorSource.class);
        for (RumorSource source : RumorSource.values()) {
            approval.put(source, config.getBoolean("approval." + source.key()));
        }
        return new Settings(
                read.choice("language", List.of("fr", "en")),
                new Npcs(
                        config.getBoolean("npcs.discreet"),
                        spawnDistance,
                        Math.max(spawnDistance + 8, read.integer("npcs.despawn-distance", 16, 160)),
                        read.integer("npcs.walk-distance", 0, 160),
                        read.integer("npcs.max-active", 0, 500),
                        read.integer("npcs.max-per-player", 0, 200),
                        read.integer("npcs.check-interval", 5, 200),
                        read.number("npcs.min-tps", 0, 20),
                        config.getBoolean("npcs.collision"),
                        config.getBoolean("npcs.show-names"),
                        config.getBoolean("npcs.shown-by-default")),
                new Movement(
                        read.choice("movement.mode", List.of("random", "static")).equals("static")
                                ? Behavior.Mode.STATIC : Behavior.Mode.RANDOM,
                        read.number("movement.speed", 0.2, 6) / 20,
                        read.number("movement.speed-variation", 0, 0.9),
                        read.number("movement.lateral-offset", 0, 3),
                        read.number("movement.pause-chance", 0, 1),
                        read.range("movement.pause-duration"),
                        read.number("movement.u-turn-chance", 0, 1),
                        read.choice("movement.night", List.of("stay", "home")).equals("home")),
                List.copyOf(config.getStringList("skins.pool")),
                new Bubbles(
                        read.choice("bubbles.position", List.of("side", "above")).equals("side"),
                        read.integer("bubbles.distance", 4, 64),
                        read.integer("bubbles.line-width", 60, 400),
                        (float) read.number("bubbles.size", 0.3, 3),
                        read.color("bubbles.background"),
                        read.color("bubbles.text")),
                new Rumors(
                        read.integer("rumors.teaser-distance", 1, 32),
                        read.number("rumors.teaser-seconds", 1, 60),
                        read.integer("rumors.cooldown", 0, 86_400),
                        read.range("rumors.delay-minutes"),
                        read.number("rumors.lifetime-days", 0.01, 365),
                        read.number("rumors.chat-chance", 0, 1),
                        read.integer("rumors.max-length", 20, 256),
                        List.copyOf(config.getStringList("rumors.forbidden-words")),
                        config.getBoolean("rumors.sources.staff.enabled")),
                new Shops(
                        config.getBoolean("rumors.sources.shops.enabled"),
                        config.getBoolean("rumors.sources.shops.new-shop"),
                        config.getBoolean("rumors.sources.shops.out-of-stock"),
                        config.getBoolean("rumors.sources.shops.price-drop"),
                        read.number("rumors.sources.shops.min-price-drop", 0, 100) / 100,
                        read.number("rumors.sources.shops.hours-between", 0, 8760)),
                new Players(
                        config.getBoolean("rumors.sources.players.enabled"),
                        read.integer("rumors.sources.players.price", 0, 2304),
                        read.item("rumors.sources.players.currency"),
                        read.integer("rumors.sources.players.max-per-day", 0, 100)),
                new Integrations(
                        config.getBoolean("integrations.armor-plus"),
                        config.getBoolean("integrations.shopkeeper-unifier")),
                new Approval(approval, config.getBoolean("approval.notify"),
                        read.number("approval.expire-days", 0.01, 365)));
    }

    /** Lecture tolérante : une faute de frappe ne doit pas empêcher le serveur de démarrer. */
    private record Reader(FileConfiguration config, Consumer<String> warnings) {

        double number(String key, double min, double max) {
            Object value = config.get(key);
            if (!(value instanceof Number number)) {
                return ((Number) reject(key, value)).doubleValue();
            }
            double limited = Math.clamp(number.doubleValue(), min, max);
            if (limited != number.doubleValue()) {
                warnings.accept("%s : %s est hors limites, %s est utilisé.".formatted(key, value, limited));
            }
            return limited;
        }

        int integer(String key, int min, int max) {
            return (int) number(key, min, max);
        }

        Range range(String key) {
            try {
                return Range.parse(String.valueOf(config.get(key)));
            } catch (IllegalArgumentException _) {
                return Range.parse(String.valueOf(reject(key, config.get(key))));
            }
        }

        String choice(String key, List<String> choices) {
            String written = String.valueOf(config.get(key)).toLowerCase(Locale.ROOT);
            return choices.contains(written) ? written : String.valueOf(reject(key, written));
        }

        TextColor color(String key) {
            TextColor color = TextColor.fromHexString(String.valueOf(config.get(key)));
            return color != null ? color
                    : Objects.requireNonNull(TextColor.fromHexString(String.valueOf(reject(key, config.get(key)))));
        }

        Material item(String key) {
            Material material = Material.matchMaterial(String.valueOf(config.get(key)));
            return material != null && material.isItem() ? material
                    : Objects.requireNonNull(Material.matchMaterial(String.valueOf(reject(key, config.get(key)))));
        }

        private Object reject(String key, Object value) {
            Object original = Objects.requireNonNull(Objects.requireNonNull(config.getDefaults()).get(key));
            warnings.accept("%s : « %s » n'est pas valable, « %s » est utilisé.".formatted(key, value, original));
            return original;
        }
    }
}
