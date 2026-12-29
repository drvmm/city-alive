package fr.drvm.cityalive.npc;

import java.util.function.BooleanSupplier;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** Qui voit les passants : ceux à qui le staff le permet, tant qu'ils ne les masquent pas avec /rp. */
public final class Roleplay {

    /** Voir les passants. Sans elle, il n'y en a aucun autour du joueur. */
    public static final String SEE = "cityalive.npcs";
    /** Les afficher ou les masquer pour soi. Sans elle, le réglage du serveur s'applique. */
    public static final String CHOOSE = "cityalive.rp";

    private final NamespacedKey choice;
    private final BooleanSupplier shownByDefault;

    public Roleplay(Plugin plugin, BooleanSupplier shownByDefault) {
        choice = new NamespacedKey(plugin, "rp");
        this.shownByDefault = shownByDefault;
    }

    public boolean includes(Player player) {
        if (!player.hasPermission(SEE)) {
            return false;
        }
        Boolean chosen = player.hasPermission(CHOOSE)
                ? player.getPersistentDataContainer().get(choice, PersistentDataType.BOOLEAN) : null;
        return chosen == null ? shownByDefault.getAsBoolean() : chosen;
    }

    /** Le choix est gardé avec les données du joueur, d'une connexion à l'autre. */
    public boolean toggle(Player player) {
        boolean shown = !includes(player);
        player.getPersistentDataContainer().set(choice, PersistentDataType.BOOLEAN, shown);
        return shown;
    }
}
