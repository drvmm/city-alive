package fr.drvm.cityalive;

import java.util.Locale;

import org.bukkit.Bukkit;

/** Où en est la liaison avec un plugin facultatif. */
public enum Link {

    USED,
    /** Installé, mais coupé dans config.yml. */
    OFF,
    ABSENT,
    /** Installé et voulu, mais sa version n'est pas reconnue. */
    UNKNOWN;

    /**
     * @param wanted la liaison est demandée dans config.yml
     * @param used   elle fonctionne
     */
    static Link of(String plugin, boolean wanted, boolean used) {
        if (used) {
            return USED;
        }
        if (!Bukkit.getPluginManager().isPluginEnabled(plugin)) {
            return ABSENT;
        }
        return wanted ? UNKNOWN : OFF;
    }

    public String key() {
        return "stats.link." + name().toLowerCase(Locale.ROOT);
    }
}
