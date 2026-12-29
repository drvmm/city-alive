package fr.drvm.cityalive.shop;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonParser;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemEnchantments;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.flattener.ComponentFlattener;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

/**
 * Noms des objets en texte simple, pour le site et la recherche.
 *
 * <p>Le serveur ne connaît que l'anglais. Le fichier de langue est donc téléchargé une fois
 * chez Mojang ; en cas d'échec, les noms restent en anglais. Utilisable depuis n'importe quel thread.
 */
public final class ItemNames {

    private static final Pattern ARGUMENT = Pattern.compile("%(?:(\\d+)\\$)?s");
    /** Noms des objets que rien ne personnalise : la plupart de ceux que contiennent les boîtes. */
    private static final Map<Material, Component> ORDINARY = new ConcurrentHashMap<>();

    private final Path directory;
    private final String language;
    private final ComponentLogger logger;
    private final PlainTextComponentSerializer english = PlainTextComponentSerializer.plainText();
    private final PlainTextComponentSerializer translated = PlainTextComponentSerializer.builder()
            .flattener(ComponentFlattener.basic().toBuilder()
                    .mapper(TranslatableComponent.class, this::translate)
                    .build())
            .build();
    private volatile Map<String, String> translations = Map.of();

    public ItemNames(Path directory, String language, ComponentLogger logger) {
        this.directory = directory;
        this.language = language;
        this.logger = logger;
    }

    public String language() {
        return language;
    }

    /** Vrai une fois le fichier de langue chargé. */
    public boolean isTranslated() {
        return !translations.isEmpty();
    }

    public String name(ItemStack item) {
        return name(describe(item));
    }

    public String name(Component name) {
        return translated.serialize(name);
    }

    public String englishName(ItemStack item) {
        return englishName(describe(item));
    }

    public String englishName(Component name) {
        return english.serialize(name);
    }

    /** Le nom de l'objet, suivi de ses enchantements. */
    public static Component describe(ItemStack item) {
        if (!item.hasItemMeta()) {
            return ORDINARY.computeIfAbsent(item.getType(), _ -> item.effectiveName());
        }
        Component name = item.effectiveName();
        ItemEnchantments book = item.getData(DataComponentTypes.STORED_ENCHANTMENTS);
        Map<Enchantment, Integer> enchantments = book != null ? book.enchantments() : item.getEnchantments();
        if (enchantments.isEmpty()) {
            return name;
        }
        Component details = Component.empty();
        String separator = "";
        for (Map.Entry<Enchantment, Integer> enchantment : enchantments.entrySet()) {
            details = details.append(Component.text(separator))
                    .append(enchantment.getKey().displayName(enchantment.getValue()));
            separator = ", ";
        }
        return Component.text().append(name, Component.text(" ("), details, Component.text(")")).build();
    }

    private String translate(TranslatableComponent component) {
        String pattern = translations.get(component.key());
        if (pattern == null) {
            return english.serialize(component.children(List.of()));
        }
        Matcher matcher = ARGUMENT.matcher(pattern);
        StringBuilder text = new StringBuilder();
        int next = 0;
        while (matcher.find()) {
            int index = matcher.group(1) == null ? next++ : Integer.parseInt(matcher.group(1)) - 1;
            String argument = index < component.arguments().size()
                    ? translated.serialize(component.arguments().get(index).asComponent())
                    : "";
            matcher.appendReplacement(text, Matcher.quoteReplacement(argument));
        }
        return matcher.appendTail(text).toString();
    }

    /** Lit le fichier de langue, après l'avoir téléchargé si besoin. Bloquant. */
    public void load() {
        if (language.equals("en_us")) {
            return;
        }
        String version = Bukkit.getMinecraftVersion();
        Path file = directory.resolve(language + "-" + version + ".json");
        try {
            if (!Files.exists(file)) {
                MojangFiles.downloadAsset(version, "minecraft/lang/" + language + ".json", file);
            }
            Map<String, String> loaded = new HashMap<>();
            try (Reader reader = Files.newBufferedReader(file)) {
                JsonParser.parseReader(reader).getAsJsonObject().entrySet()
                        .forEach(entry -> loaded.put(entry.getKey(), entry.getValue().getAsString()));
            }
            translations = Map.copyOf(loaded);
        } catch (IOException | RuntimeException e) {
            logger.warn("Noms d'objets en anglais : langue {} indisponible ({})", language, e.toString());
        }
    }
}
