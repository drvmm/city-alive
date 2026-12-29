package fr.drvm.cityalive.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalTime;
import java.util.Set;
import java.util.stream.Collectors;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class BehaviorTest {

    @Test
    void theDayStartsAtSix() {
        assertEquals(LocalTime.of(6, 0), Behavior.timeOfDay(0));
        assertEquals(LocalTime.NOON, Behavior.timeOfDay(6000));
        assertEquals(LocalTime.MIDNIGHT, Behavior.timeOfDay(18_000));
        assertEquals(LocalTime.of(6, 0), Behavior.timeOfDay(24_000));
    }

    @Test
    void readsTimesAsPeopleWriteThem() {
        assertEquals(LocalTime.of(8, 0), Behavior.parseTime("8"));
        assertEquals(LocalTime.of(8, 30), Behavior.parseTime("8:30"));
        assertEquals(LocalTime.of(8, 30), Behavior.parseTime("08:30"));
        assertNull(Behavior.parseTime("24:00"));
        assertNull(Behavior.parseTime("8:75"));
        assertNull(Behavior.parseTime("midi"));
    }

    @Test
    void readsUnquotedTimesOfAYamlFile() throws InvalidConfigurationException {
        YamlConfiguration file = new YamlConfiguration();
        file.loadFromString("10:30: agora\n08:00: maison\n'21:15': temple\n9: puits\n0:20: port\n1:15: phare\n");
        assertEquals(Set.of(LocalTime.of(10, 30), LocalTime.of(8, 0), LocalTime.of(21, 15), LocalTime.of(9, 0), LocalTime.of(0, 20), LocalTime.of(1, 15)),
                file.getKeys(false).stream().map(Census::time).collect(Collectors.toSet()));
    }

    @Test
    void theLastPlaceOfTheDayLastsUntilMorning() {
        Behavior day = Behavior.strolling().with(LocalTime.of(8, 0), "agora").with(LocalTime.of(20, 0), "maison");
        assertEquals("agora", day.placeAt(LocalTime.of(8, 0)));
        assertEquals("agora", day.placeAt(LocalTime.of(19, 59)));
        assertEquals("maison", day.placeAt(LocalTime.of(23, 0)));
        assertEquals("maison", day.placeAt(LocalTime.of(3, 0)));
        assertNull(Behavior.strolling().placeAt(LocalTime.NOON));
    }
}
