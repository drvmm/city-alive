package fr.drvm.cityalive.rumor;

import java.util.Locale;

/** D'où vient une rumeur. Seules les personnes autorisées l'apprennent, jamais les passants. */
public enum RumorSource {

    SHOPS, STAFF, PLAYERS;

    /** Son nom dans config.yml, messages.yml et les permissions. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
