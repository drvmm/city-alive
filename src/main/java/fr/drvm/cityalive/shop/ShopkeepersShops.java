package fr.drvm.cityalive.shop;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.nisovin.shopkeepers.api.ShopkeepersAPI;
import com.nisovin.shopkeepers.api.events.ShopkeeperAddedEvent;
import com.nisovin.shopkeepers.api.events.ShopkeeperEditedEvent;
import com.nisovin.shopkeepers.api.events.ShopkeeperRemoveEvent;
import com.nisovin.shopkeepers.api.events.ShopkeeperTradeCompletedEvent;
import com.nisovin.shopkeepers.api.shopkeeper.Shopkeeper;
import com.nisovin.shopkeepers.api.shopkeeper.TradingRecipe;
import com.nisovin.shopkeepers.api.shopkeeper.admin.AdminShopkeeper;
import com.nisovin.shopkeepers.api.shopkeeper.player.PlayerShopkeeper;
import com.nisovin.shopkeepers.api.shopkeeper.player.buy.BuyingPlayerShopkeeper;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Les boutiques lues directement dans Shopkeepers, quand Shopkeeper Unifier n'est pas là. Le stock d'une boutique de
 * joueur est dans ses coffres : on attend qu'ils soient chargés, sans jamais les charger pour ça.
 */
final class ShopkeepersShops implements ShopSource, Listener {

    /** Boutiques relues au plus à chaque passage. */
    private static final int AT_ONCE = 20;

    private final TradeReader trades;
    private final Set<UUID> toRead = new LinkedHashSet<>();
    private boolean changed = true;

    ShopkeepersShops(Plugin plugin, TradeReader trades) {
        this.trades = trades;
        ShopkeepersAPI.getShopkeeperRegistry().getAllShopkeepers().forEach(keeper -> toRead.add(keeper.getUniqueId()));
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public String name() {
        return "Shopkeepers";
    }

    @Override
    public boolean changed() {
        return changed || !toRead.isEmpty();
    }

    @Override
    public Update read() {
        changed = false;
        Set<UUID> present = ShopkeepersAPI.getShopkeeperRegistry().getAllShopkeepers().stream()
                .filter(ShopkeepersShops::isPublic).map(Shopkeeper::getUniqueId).collect(Collectors.toSet());
        toRead.retainAll(present);
        List<ShopView> read = new ArrayList<>();
        for (Iterator<UUID> waiting = toRead.iterator(); waiting.hasNext() && read.size() < AT_ONCE; ) {
            Shopkeeper keeper = Objects.requireNonNull(ShopkeepersAPI.getShopkeeperRegistry().getShopkeeperByUniqueId(waiting.next()));
            if (stockLoaded(keeper)) {
                read.add(view(keeper));
                waiting.remove();
            }
        }
        return new Update(present, read);
    }

    @Override
    public void close() {
        HandlerList.unregisterAll(this);
    }

    /** Une boutique réservée à certains ne fait pas parler d'elle. */
    private static boolean isPublic(Shopkeeper keeper) {
        return !(keeper instanceof AdminShopkeeper shop) || shop.getTradePermission() == null || shop.getTradePermission().isEmpty();
    }

    private static boolean stockLoaded(Shopkeeper keeper) {
        return !(keeper instanceof PlayerShopkeeper shop) || shop.getContainers().stream().allMatch(container -> {
            World world = Bukkit.getWorld(container.getWorldName());
            return world != null && world.isChunkLoaded(container.getX() >> 4, container.getZ() >> 4);
        });
    }

    @SuppressWarnings("deprecation") // Les noms de Shopkeepers portent encore les anciens codes de couleur.
    private ShopView view(Shopkeeper keeper) {
        boolean buying = keeper instanceof BuyingPlayerShopkeeper;
        String owner = keeper instanceof PlayerShopkeeper shop ? shop.getOwnerName() : null;
        return new ShopView(keeper.getUniqueId(), ChatColor.stripColor(keeper.getName()).strip(), owner, buying,
                keeper.getTradingRecipes(null).stream().map(recipe -> read(recipe, buying)).toList());
    }

    private ShopView.Trade read(TradingRecipe recipe, boolean buying) {
        ItemStack second = recipe.getItem2() == null ? null : recipe.getItem2().copy();
        return trades.read(recipe.getResultItem().copy(), recipe.getItem1().copy(), second, recipe.isOutOfStock(), buying);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onAdded(ShopkeeperAddedEvent event) {
        toRead.add(event.getShopkeeper().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onEdited(ShopkeeperEditedEvent event) {
        toRead.add(event.getShopkeeper().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onTrade(ShopkeeperTradeCompletedEvent event) {
        toRead.add(event.getCompletedTrade().getShopkeeper().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onRemoved(ShopkeeperRemoveEvent event) {
        changed = true;
    }
}
