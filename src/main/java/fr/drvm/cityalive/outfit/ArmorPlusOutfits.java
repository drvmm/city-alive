package fr.drvm.cityalive.outfit;

import fr.drvm.armorplus.api.ArmorLooks;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/** Les tenues d'Armor+. À ne charger que si le plugin est là. */
public final class ArmorPlusOutfits implements Outfits {

    public static final String PLUGIN = "ArmorPlus";

    private final Plugin armorPlus;

    public ArmorPlusOutfits(Plugin armorPlus) {
        this.armorPlus = armorPlus;
    }

    @Override
    public @Nullable String worn(Player player) {
        ArmorLooks looks = Bukkit.getServicesManager().load(ArmorLooks.class);
        String look = looks == null ? null : looks.current(player).orElse(null);
        // Une armure cachée le reste : personne n'en parle, sinon les passants trahiraient sa présence.
        if (look == null || look.equals(ArmorLooks.HIDDEN)) {
            return null;
        }
        ConfigurationSection provided = armorPlus.getConfig().getConfigurationSection("looks." + look);
        if (provided == null) {
            return creationName(look);
        }
        String name = MiniMessage.miniMessage().stripTags(provided.getString("name", "")).strip();
        return name.isEmpty() || onlyHides(provided.getConfigurationSection("pieces")) ? null : name;
    }

    /** « cape_de_nuit.1a2b3c4d » : une création de joueur, dont la fin identifie son auteur. */
    static @Nullable String creationName(String look) {
        int author = look.lastIndexOf('.');
        String name = (author < 0 ? look : look.substring(0, author)).replace('_', ' ').strip();
        return name.isEmpty() ? null : name;
    }

    private static boolean onlyHides(@Nullable ConfigurationSection pieces) {
        return pieces != null && pieces.getKeys(false).stream()
                .allMatch(piece -> ArmorLooks.HIDDEN.equals(pieces.getString(piece)));
    }
}
