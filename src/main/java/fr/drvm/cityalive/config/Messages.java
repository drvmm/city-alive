package fr.drvm.cityalive.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Textes de messages.yml. Une clé absente du fichier du serveur reprend le texte d'origine. */
public final class Messages {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final String FILE = "messages.yml";

    private final YamlConfiguration texts;

    /** @param provided textes d'origine, ceux du jar */
    public Messages(YamlConfiguration texts, YamlConfiguration provided) {
        this.texts = texts;
        texts.setDefaults(provided);
    }

    /** @param language langue des textes d'origine, fr ou en */
    public static Messages load(JavaPlugin plugin, String language) {
        File file = new File(plugin.getDataFolder(), FILE);
        try {
            if (!file.exists()) {
                Files.createDirectories(file.toPath().getParent());
                try (InputStream original = resource(plugin, language)) {
                    Files.copy(original, file.toPath());
                }
            }
            try (Reader provided = new InputStreamReader(resource(plugin, language), StandardCharsets.UTF_8)) {
                return new Messages(YamlConfiguration.loadConfiguration(file), YamlConfiguration.loadConfiguration(provided));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de préparer messages.yml", e);
        }
    }

    private static InputStream resource(JavaPlugin plugin, String language) {
        return Objects.requireNonNull(plugin.getResource("messages/" + language + ".yml"));
    }

    public Component get(String key, TagResolver... tags) {
        return MINI.deserialize(Objects.requireNonNullElse(texts.getString(key), key), tags);
    }

    public void send(Audience audience, String key, TagResolver... tags) {
        send(audience, get(key, tags));
    }

    public void send(Audience audience, Component text) {
        audience.sendMessage(get("prefix").append(text));
    }

    /** Un des textes de la liste, sans mise en forme : c'est ce que dit un passant. */
    public String oneOf(RandomGenerator random, String key, TagResolver... tags) {
        List<String> choices = list(key);
        return choices.isEmpty() ? ""
                : PlainTextComponentSerializer.plainText().serialize(MINI.deserialize(choices.get(random.nextInt(choices.size())), tags));
    }

    /** Une liste vidée par le serveur le reste ; seule une liste absente reprend celle d'origine. */
    public List<String> list(String key) {
        return texts.contains(key, true) ? texts.getStringList(key)
                : Objects.requireNonNull(texts.getDefaults()).getStringList(key);
    }

    public static TagResolver tag(String name, Object value) {
        return Placeholder.unparsed(name, String.valueOf(value));
    }
}
