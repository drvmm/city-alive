package fr.drvm.cityalive.shop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.drvm.shopkeeperunifier.ShopkeeperUnifier;
import fr.drvm.shopkeeperunifier.catalog.Shop;
import org.bukkit.plugin.Plugin;

/**
 * Le catalogue de Shopkeeper Unifier : ses noms, ses stocks déjà connus, et seulement les boutiques qu'il montre à
 * tous. À ne charger que si le plugin est là.
 */
final class UnifierShops implements ShopSource {

    private final ShopkeeperUnifier unifier;
    private final TradeReader trades;
    /** Le catalogue garde le même objet tant qu'une boutique ne change pas. */
    private final Map<UUID, Shop> seen = new HashMap<>();
    private long version = -1;

    UnifierShops(Plugin unifier, TradeReader trades) {
        this.unifier = (ShopkeeperUnifier) unifier;
        this.trades = trades;
        this.unifier.catalog().version();
    }

    @Override
    public String name() {
        return "ShopkeeperUnifier";
    }

    @Override
    public boolean changed() {
        return unifier.catalog().version() != version;
    }

    @Override
    public Update read() {
        version = unifier.catalog().version();
        Map<UUID, Shop> shown = new HashMap<>();
        List<ShopView> changed = new ArrayList<>();
        for (Shop shop : unifier.catalog().publicShops()) {
            shown.put(shop.id(), shop);
            if (seen.get(shop.id()) != shop) {
                changed.add(view(shop));
            }
        }
        seen.clear();
        seen.putAll(shown);
        return new Update(Set.copyOf(shown.keySet()), changed);
    }

    private ShopView view(Shop shop) {
        boolean buying = shop.kind() == Shop.Kind.BUYING;
        return new ShopView(shop.id(), shop.name(), shop.owner(), buying, !shop.offersKnown() ? null : shop.offers().stream()
                .map(offer -> trades.read(offer.result(), offer.cost(), offer.secondCost(), offer.outOfStock(), buying))
                .toList());
    }
}
