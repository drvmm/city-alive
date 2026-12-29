package fr.drvm.cityalive.outfit;

import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Ce qu'un passant remarque de la tenue d'un joueur. */
@FunctionalInterface
public interface Outfits {

    /** Sans plugin de tenues, il n'y a rien à remarquer. */
    Outfits NONE = _ -> null;

    /** @return le nom de la tenue portée, ou null s'il n'y a rien à en dire */
    @Nullable String worn(Player player);
}
