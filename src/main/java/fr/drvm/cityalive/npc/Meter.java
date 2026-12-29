package fr.drvm.cityalive.npc;

/** Le temps que prend le plugin au serveur, en moyenne sur les dernières secondes. */
final class Meter {

    /** Ticks entre deux moyennes. */
    private static final int WINDOW = 200;

    private long spent;
    private int since;
    private double latest;

    void add(long nanoseconds) {
        spent += nanoseconds;
    }

    void roll(int now) {
        if (now - since >= WINDOW) {
            latest = spent / 1e6 / (now - since);
            spent = 0;
            since = now;
        }
    }

    double millisecondsPerTick() {
        return latest;
    }
}
