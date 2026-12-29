package fr.drvm.cityalive;

import com.destroystokyo.paper.event.player.PlayerUseUnknownEntityEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Relie le jeu aux passants : clics, connexions et changements de monde. */
final class CityListener implements Listener {

    /** Une téléportation de plus de blocs que cela change le décor. */
    private static final int NEW_SCENERY = 48;

    private final CityAlive plugin;

    CityListener(CityAlive plugin) {
        this.plugin = plugin;
    }

    /** Les passants n'existent que chez les joueurs : pour le serveur, ce sont des entités inconnues. */
    @EventHandler
    void onClick(PlayerUseUnknownEntityEvent event) {
        // Un clic arrive deux fois, avec et sans la position visée.
        if (event.isAttack() || event.getHand() != EquipmentSlot.HAND || event.getClickedRelativePosition() == null
                || !plugin.crowd().isCitizen(event.getEntityId())) {
            return;
        }
        Player player = event.getPlayer();
        if (player.isSneaking() && plugin.rumors().welcomes(player)) {
            plugin.dialogs().propose(player, "");
        } else {
            plugin.crowd().address(player, event.getEntityId());
        }
    }

    @EventHandler
    void onJoin(PlayerJoinEvent event) {
        plugin.rumors().welcome(event.getPlayer());
        plugin.crowd().hurry();
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.crowd().forget(player);
        plugin.recorder().forget(player);
        plugin.rumors().book().forget(player.getUniqueId());
    }

    /** Le jeu a oublié toutes les entités du monde quitté. */
    @EventHandler
    void onWorldChange(PlayerChangedWorldEvent event) {
        plugin.crowd().forget(event.getPlayer());
        plugin.crowd().hurry();
    }

    @EventHandler
    void onRespawn(PlayerRespawnEvent event) {
        plugin.crowd().forget(event.getPlayer());
        plugin.crowd().hurry();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onTeleport(PlayerTeleportEvent event) {
        if (event.getFrom().getWorld() == event.getTo().getWorld()
                && event.getFrom().distanceSquared(event.getTo()) > NEW_SCENERY * NEW_SCENERY) {
            plugin.crowd().land(event.getPlayer());
        }
    }

    @EventHandler
    void onWorldLoad(WorldLoadEvent event) {
        plugin.crowd().restart();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onWorldUnload(WorldUnloadEvent event) {
        plugin.crowd().restart();
    }
}
