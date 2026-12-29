package fr.drvm.cityalive.config;

import java.util.random.RandomGenerator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Un intervalle comme « 5-20 », ou un seul nombre. */
public record Range(double min, double max) {

    private static final Pattern WRITTEN = Pattern.compile("\\s*(\\d+(?:\\.\\d+)?)\\s*(?:-\\s*(\\d+(?:\\.\\d+)?)\\s*)?");

    public static Range parse(String text) {
        Matcher written = WRITTEN.matcher(text);
        if (!written.matches()) {
            throw new IllegalArgumentException("Intervalle attendu, comme « 5-20 » : " + text);
        }
        double first = Double.parseDouble(written.group(1));
        double second = written.group(2) == null ? first : Double.parseDouble(written.group(2));
        return new Range(Math.min(first, second), Math.max(first, second));
    }

    public double pick(RandomGenerator random) {
        return min + random.nextDouble() * (max - min);
    }
}
