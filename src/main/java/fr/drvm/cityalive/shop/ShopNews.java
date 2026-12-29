package fr.drvm.cityalive.shop;

import org.jspecify.annotations.Nullable;

/**
 * Un événement qui mérite qu'on en parle.
 *
 * @param trade l'échange concerné ; pour une ouverture, le premier de la boutique
 */
public record ShopNews(Kind kind, ShopView shop, ShopView.@Nullable Trade trade) {

    public enum Kind {
        NEW_SHOP("new-shop"),
        NEW_BUYER("new-buyer"),
        OUT_OF_STOCK("out-of-stock"),
        PRICE_DROP("price-drop");

        private final String key;

        Kind(String key) {
            this.key = key;
        }

        /** Son nom dans messages.yml. */
        public String key() {
            return key;
        }
    }
}
