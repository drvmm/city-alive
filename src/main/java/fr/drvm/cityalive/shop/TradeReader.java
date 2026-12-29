package fr.drvm.cityalive.shop;

import java.util.Arrays;
import java.util.Locale;

import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Traduit les échanges des boutiques en mots. */
final class TradeReader {

    private final ItemNames names;

    TradeReader(ItemNames names) {
        this.names = names;
    }

    /** @param buying vrai si la boutique achète : ce dont on parle est alors ce qu'elle demande */
    ShopView.Trade read(ItemStack result, ItemStack cost, @Nullable ItemStack secondCost, boolean outOfStock, boolean buying) {
        ItemStack item = buying ? cost : result;
        ItemStack money = buying ? result : cost;
        String key = key(item) + '|' + key(money);
        if (secondCost != null) {
            // Un prix en deux objets ne se compare qu'à second objet égal.
            key += '|' + key(secondCost) + 'x' + secondCost.getAmount();
        }
        return new ShopView.Trade(key, name(item), item.getAmount(), money.getAmount(), name(money), !outOfStock);
    }

    /** Le nom d'un objet au milieu d'une phrase ; celui donné par un joueur reste tel quel. */
    private String name(ItemStack item) {
        String name = names.name(item);
        return item.hasData(DataComponentTypes.CUSTOM_NAME) ? name : name.toLowerCase(Locale.ROOT);
    }

    private static String key(ItemStack item) {
        String type = item.getType().getKey().getKey();
        return item.hasItemMeta() ? type + '#' + Integer.toHexString(Arrays.hashCode(item.asOne().serializeAsBytes())) : type;
    }
}
