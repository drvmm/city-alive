package fr.drvm.cityalive.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import fr.drvm.cityalive.config.Settings;
import org.junit.jupiter.api.Test;

class ShopLedgerTest {

    private static final long HOUR = 3_600_000;
    private static final UUID SHOP = new UUID(0, 1);
    private static final Settings.Shops SETTINGS = new Settings.Shops(true, true, true, true, 10, 6);

    private final ShopLedger ledger = new ShopLedger();

    private static ShopView.Trade sword(int price, boolean inStock) {
        return new ShopView.Trade("sword", "Épée", 1, price, "Émeraude", inStock);
    }

    private static ShopView shop(boolean buying, ShopView.Trade... trades) {
        return new ShopView(SHOP, "Chez Zoé", null, buying, List.of(trades));
    }

    private List<ShopNews.Kind> read(long now, ShopView shop) {
        return ledger.update("test", new ShopSource.Update(Set.of(SHOP), List.of(shop)), SETTINGS, now)
                .news().stream().map(ShopNews::kind).toList();
    }

    private void discover() {
        ledger.update("test", new ShopSource.Update(Set.of(), List.of()), SETTINGS, 0);
    }

    @Test
    void shopsThatWereAlreadyThereAreNotNews() {
        assertEquals(List.of(), read(0, shop(false, sword(10, true))));
    }

    @Test
    void aShopOpensWithItsFirstTrade() {
        discover();
        assertEquals(List.of(), read(0, shop(false)));
        assertEquals(List.of(ShopNews.Kind.NEW_SHOP), read(1, shop(false, sword(10, true))));
        assertEquals(List.of(), read(2, shop(false, sword(10, true))));
    }

    @Test
    void aBuyingShopOnlyMakesNewsWhenItOpens() {
        discover();
        assertEquals(List.of(ShopNews.Kind.NEW_BUYER), read(0, shop(true, sword(10, true))));
        assertEquals(List.of(), read(1, shop(true, sword(2, false))));
    }

    @Test
    void anEmptyShelfIsNoticedOnceInAWhile() {
        read(0, shop(false, sword(10, true)));
        assertEquals(List.of(ShopNews.Kind.OUT_OF_STOCK), read(1, shop(false, sword(10, false))));
        read(2, shop(false, sword(10, true)));
        assertEquals(List.of(), read(3, shop(false, sword(10, false))));
        read(4, shop(false, sword(10, true)));
        assertEquals(List.of(ShopNews.Kind.OUT_OF_STOCK), read(7 * HOUR, shop(false, sword(10, false))));
    }

    @Test
    void onlyARealDropIsWorthTelling() {
        read(0, shop(false, sword(100, true)));
        assertEquals(List.of(), read(1, shop(false, sword(95, true))));
        assertEquals(List.of(ShopNews.Kind.PRICE_DROP), read(2, shop(false, sword(80, true))));
        assertEquals(List.of(), read(3, shop(false, sword(120, true))));
    }

    @Test
    void aClosedShopIsForgotten() {
        read(0, shop(false, sword(10, true)));
        assertEquals(List.of(SHOP), ledger.update("test", new ShopSource.Update(Set.of(), List.of()), SETTINGS, 1).gone());
    }

    @Test
    void changingSourceAnnouncesNothing() {
        discover();
        assertEquals(List.of(), ledger.update("autre",
                new ShopSource.Update(Set.of(SHOP), List.of(shop(false, sword(10, true)))), SETTINGS, 1).news());
    }

    @Test
    void theLedgerSurvivesARestart() {
        read(0, shop(false, sword(10, true)));
        ShopLedger reopened = new ShopLedger();
        reopened.load(ledger.data());
        assertEquals(ShopNews.Kind.OUT_OF_STOCK, reopened.update("test",
                new ShopSource.Update(Set.of(SHOP), List.of(shop(false, sword(10, false)))), SETTINGS, 1).news().getFirst().kind());
    }
}
