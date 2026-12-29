package fr.drvm.cityalive.shop;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import fr.drvm.cityalive.config.Settings;
import org.jspecify.annotations.Nullable;

/** Se souvient de chaque boutique, pour remarquer ce qui y change. Ne connaît rien de Minecraft. */
public final class ShopLedger {

    /** Dernier état connu d'un échange. */
    public record Known(double unitPrice, boolean inStock) {
    }

    /**
     * @param opened vrai une fois son ouverture remarquée, ou si elle était là avant nous
     * @param told quand on a parlé d'elle pour la dernière fois, par sorte de nouvelle
     */
    public record Entry(boolean opened, Map<String, Known> trades, Map<ShopNews.Kind, Long> told) {
    }

    /** Copie du registre, pour l'enregistrer. */
    public record Data(@Nullable String source, Map<UUID, Entry> shops) {
    }

    private final Map<UUID, Entry> shops = new HashMap<>();
    private @Nullable String source;

    public void load(Data data) {
        source = data.source();
        data.shops().forEach((id, entry) -> {
            Map<ShopNews.Kind, Long> told = new EnumMap<>(ShopNews.Kind.class);
            told.putAll(entry.told());
            shops.put(id, new Entry(entry.opened(), Map.copyOf(entry.trades()), told));
        });
    }

    public Data data() {
        return new Data(source, Map.copyOf(shops));
    }

    /** Ce qu'on apprend d'une lecture : les nouvelles, et les boutiques dont il ne faut plus parler. */
    public record Findings(List<ShopNews> news, List<UUID> gone) {
    }

    /** À la première lecture d'une source, les boutiques sont notées sans rien annoncer. */
    public Findings update(String from, ShopSource.Update update, Settings.Shops settings, long now) {
        boolean discovering = !from.equals(source);
        source = from;
        List<UUID> gone = shops.keySet().stream().filter(id -> !update.present().contains(id)).toList();
        gone.forEach(shops::remove);
        List<ShopNews> news = new ArrayList<>();
        if (discovering) {
            // Celles dont les échanges ne sont pas encore lisibles sont là depuis longtemps, elles aussi.
            update.present().forEach(id -> shops.put(id, new Entry(true, Map.of(), new EnumMap<>(ShopNews.Kind.class))));
        }
        for (ShopView shop : update.changed()) {
            if (shop.trades() != null) {
                compare(shop, shop.trades(), settings, now, news);
            }
        }
        return new Findings(news, gone);
    }

    private void compare(ShopView shop, List<ShopView.Trade> trades, Settings.Shops settings, long now, List<ShopNews> news) {
        Entry before = shops.getOrDefault(shop.id(), new Entry(false, Map.of(), new EnumMap<>(ShopNews.Kind.class)));
        Map<String, Known> known = new HashMap<>();
        for (ShopView.Trade trade : trades) {
            // Le même échange proposé deux fois compte à son meilleur prix, et tant qu'il en reste.
            known.merge(trade.key(), new Known(trade.unitPrice(), trade.inStock()), (first, second) ->
                    new Known(Math.min(first.unitPrice(), second.unitPrice()), first.inStock() || second.inStock()));
        }
        shops.put(shop.id(), new Entry(before.opened() || !trades.isEmpty(), Map.copyOf(known), before.told()));
        if (trades.isEmpty()) {
            return;
        }
        if (!before.opened()) {
            if (settings.newShop()) {
                tell(shop.buying() ? ShopNews.Kind.NEW_BUYER : ShopNews.Kind.NEW_SHOP, shop, trades.getFirst(), before, settings, now, news);
            }
            return;
        }
        if (shop.buying()) {
            return;
        }
        ShopView.Trade gone = null;
        ShopView.Trade cheaper = null;
        double bestDrop = settings.minPriceDrop() / 100;
        for (ShopView.Trade trade : trades) {
            Known last = before.trades().get(trade.key());
            if (last == null) {
                continue;
            }
            Known current = known.get(trade.key());
            if (gone == null && last.inStock() && !current.inStock()) {
                gone = trade;
            }
            double drop = 1 - trade.unitPrice() / last.unitPrice();
            if (trade.inStock() && drop > 0 && drop >= bestDrop - 1e-9) {
                cheaper = trade;
                bestDrop = drop;
            }
        }
        if (gone != null && settings.outOfStock()) {
            tell(ShopNews.Kind.OUT_OF_STOCK, shop, gone, before, settings, now, news);
        }
        if (cheaper != null && settings.priceDrop()) {
            tell(ShopNews.Kind.PRICE_DROP, shop, cheaper, before, settings, now, news);
        }
    }

    private static void tell(ShopNews.Kind kind, ShopView shop, ShopView.Trade trade, Entry entry,
            Settings.Shops settings, long now, List<ShopNews> news) {
        Long last = entry.told().get(kind);
        if (last != null && now - last < settings.hoursBetween() * Duration.ofHours(1).toMillis()) {
            return;
        }
        entry.told().put(kind, now);
        news.add(new ShopNews(kind, shop, trade));
    }
}
