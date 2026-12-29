package fr.drvm.cityalive.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SettingsTest {

    private final List<String> warnings = new ArrayList<>();

    /** Sans cela, le jeu ne connaît aucun objet. */
    @BeforeAll
    static void loadItems() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static YamlConfiguration provided() {
        YamlConfiguration config = read();
        config.setDefaults(read());
        return config;
    }

    private static YamlConfiguration read() {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                Objects.requireNonNull(SettingsTest.class.getResourceAsStream("/config.yml")), StandardCharsets.UTF_8));
    }

    @Test
    void theProvidedFileIsValid() {
        Settings settings = Settings.load(provided(), warnings::add);
        assertEquals(List.of(), warnings);
        assertFalse(settings.players().enabled());
        assertTrue(settings.npcs().discreet());
        assertTrue(settings.npcs().collision());
        assertTrue(settings.npcs().shownByDefault());
        assertTrue(settings.npcs().walkDistance() < settings.npcs().spawnDistance());
        assertTrue(settings.npcs().spawnDistance() < settings.npcs().despawnDistance());
        assertTrue(settings.integrations().armorPlus());
        assertTrue(settings.integrations().shopkeeperUnifier());
    }

    @Test
    void aWrongValueIsReported() {
        YamlConfiguration config = provided();
        config.set("movement.pause-duration", "longtemps");
        Settings.load(config, warnings::add);
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains("movement.pause-duration"));
    }

    @Test
    void rangesAreReadInAnyOrder() {
        assertEquals(new Range(5, 20), Range.parse("5-20"));
        assertEquals(new Range(5, 20), Range.parse(" 20 - 5 "));
        assertEquals(new Range(1.5, 1.5), Range.parse("1.5"));
        assertThrows(IllegalArgumentException.class, () -> Range.parse("5 à 20"));
    }
}
