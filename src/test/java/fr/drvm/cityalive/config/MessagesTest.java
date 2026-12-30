package fr.drvm.cityalive.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import fr.drvm.cityalive.Link;
import fr.drvm.cityalive.rumor.RumorSource;
import fr.drvm.cityalive.shop.ShopNews;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class MessagesTest {

    /** Une clé écrite dans le code, à l'endroit où un texte est demandé. */
    private static final Pattern USED = Pattern.compile(
            "\"((?:speech|shops|propose|rumor|origin|review|letter|npc|path|zone|place|stats|rp|help|reload)\\.[a-z.-]*[a-z])\"");
    private static final Pattern LITERAL = Pattern.compile("Commands\\.literal\\(\"([a-z]+)\"\\)");
    private static final Pattern TAG = Pattern.compile("<([a-z]+)>");

    private final YamlConfiguration french = read("fr");
    private final YamlConfiguration english = read("en");

    private static YamlConfiguration read(String language) {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                Objects.requireNonNull(MessagesTest.class.getResourceAsStream("/messages/" + language + ".yml")), StandardCharsets.UTF_8));
    }

    @Test
    void bothLanguagesHaveTheSameTexts() {
        assertEquals(french.getKeys(true), english.getKeys(true));
    }

    @Test
    void bothLanguagesUseTheSameTags() {
        for (String key : french.getKeys(true)) {
            if (french.isString(key)) {
                assertEquals(tags(french.getString(key)), tags(english.getString(key)), key);
            }
        }
    }

    private static Set<String> tags(String text) {
        Set<String> tags = new TreeSet<>();
        for (Matcher tag = TAG.matcher(text); tag.find(); ) {
            tags.add(tag.group(1));
        }
        return tags;
    }

    @Test
    void everyTextUsedInTheCodeExists() throws IOException {
        Set<String> used = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                for (Matcher key = USED.matcher(Files.readString(file)); key.find(); ) {
                    used.add(key.group(1));
                }
            }
        }
        for (RumorSource source : RumorSource.values()) {
            used.add("origin." + source.key());
        }
        for (ShopNews.Kind kind : ShopNews.Kind.values()) {
            used.add("shops." + kind.key());
            used.add("shops.unnamed." + kind.key());
        }
        for (Link link : Link.values()) {
            used.add(link.key());
        }
        used.remove("shops.json");
        assertTrue(used.size() > 60, "trop peu de clés trouvées : " + used);
        used.removeIf(french::contains);
        assertEquals(Set.of(), used);
    }

    /** /city help se lit dans l'arbre des commandes : il ne lui manque que les textes. */
    @Test
    void theHelpDescribesEveryCommand() throws IOException {
        Set<String> described = new TreeSet<>(Set.of("cityalive", "help"));
        for (String key : Objects.requireNonNull(french.getConfigurationSection("help")).getKeys(true)) {
            described.add(key.substring(key.lastIndexOf('.') + 1));
        }
        for (String command : List.of("CityCommand", "RumorCommand", "RoleplayCommand")) {
            String code = Files.readString(Path.of("src/main/java/fr/drvm/cityalive/command", command + ".java"));
            for (Matcher literal = LITERAL.matcher(code); literal.find(); ) {
                assertTrue(described.contains(literal.group(1)), literal.group(1));
            }
        }
    }

    @Test
    void aMissingTextFallsBackToTheOriginal() {
        YamlConfiguration changed = new YamlConfiguration();
        changed.set("review.later", "Une autre fois");
        Messages messages = new Messages(changed, french);
        assertEquals("Une autre fois", plain(messages.get("review.later")));
        assertEquals("Aucune rumeur à valider.", plain(messages.get("review.none")));
    }

    @Test
    void whatPlayersWriteIsNeverRead() {
        Messages messages = new Messages(new YamlConfiguration(), french);
        String trap = "<red>gratuit</red> <click:run_command:'/op moi'>ici</click>";
        assertTrue(plain(messages.get("letter.refused", Messages.tag("rumor", trap))).contains(trap));
    }

    @Test
    void anEmptyListKeepsCitizensQuiet() {
        YamlConfiguration changed = new YamlConfiguration();
        changed.set("speech.outfits", List.of());
        assertEquals("", new Messages(changed, french).oneOf(new Random(1), "speech.outfits"));
        assertFalse(new Messages(new YamlConfiguration(), french).oneOf(new Random(1), "speech.outfits").isEmpty());
    }

    private static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }
}
