package fr.drvm.cityalive.npc;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.util.Collections;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import fr.drvm.cityalive.city.Place;
import org.jspecify.annotations.Nullable;

/**
 * Ce que fait un passant de ses journées.
 *
 * @param mode null pour suivre {@code movement.mode} de config.yml
 * @param post où il se tient, s'il reste sur place
 * @param schedule le nom du lieu où il se rend, pour chaque heure de départ
 */
public record Behavior(@Nullable Mode mode, @Nullable Place post, NavigableMap<LocalTime, String> schedule) {

    public static final Behavior DEFAULT = new Behavior(null, null, new TreeMap<>());

    private static final int DAY = 24 * 60;
    private static final Pattern TIME = Pattern.compile("(\\d{1,2})(?::(\\d{2}))?");

    public enum Mode {
        /** Se promène au hasard des chemins. */
        RANDOM,
        /** Reste sur place. */
        STATIC,
        /** Va d'un lieu à l'autre selon l'heure. */
        SCHEDULE
    }

    public Behavior {
        schedule = Collections.unmodifiableNavigableMap(new TreeMap<>(schedule));
    }

    public static Behavior standingAt(Place post) {
        return new Behavior(Mode.STATIC, post, new TreeMap<>());
    }

    public static Behavior strolling() {
        return new Behavior(Mode.RANDOM, null, new TreeMap<>());
    }

    /** Ajoute une heure à l'emploi du temps. */
    public Behavior with(LocalTime time, String place) {
        NavigableMap<LocalTime, String> changed = new TreeMap<>(schedule);
        changed.put(time, place);
        return new Behavior(Mode.SCHEDULE, null, changed);
    }

    /** Le lieu où il doit être à cette heure ; avant le premier départ du jour, c'est le dernier de la veille. */
    public @Nullable String placeAt(LocalTime time) {
        if (schedule.isEmpty()) {
            return null;
        }
        Map.Entry<LocalTime, String> current = schedule.floorEntry(time);
        return (current == null ? schedule.lastEntry() : current).getValue();
    }

    /** Une heure écrite « 8 », « 8:30 » ou « 08:30 » ; null si ce n'en est pas une. */
    public static @Nullable LocalTime parseTime(String written) {
        Matcher time = TIME.matcher(written);
        if (!time.matches()) {
            return null;
        }
        try {
            return LocalTime.of(Integer.parseInt(time.group(1)), time.group(2) == null ? 0 : Integer.parseInt(time.group(2)));
        } catch (DateTimeException e) {
            return null;
        }
    }

    /** L'heure de Minecraft, où le jour se lève à 6 h, au tick 0. */
    public static LocalTime timeOfDay(long worldTime) {
        long minutes = (worldTime % 24_000 * DAY / 24_000 + 6 * 60) % DAY;
        return LocalTime.ofSecondOfDay(minutes * 60);
    }
}
