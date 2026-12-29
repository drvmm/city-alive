package fr.drvm.cityalive.shop;

import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

/**
 * Une boutique, telle qu'on la connaît en ville.
 *
 * @param name vide si elle n'en a pas
 * @param buying vrai si elle achète aux joueurs au lieu de leur vendre
 * @param trades sans valeur tant qu'on n'a pas pu les lire
 */
public record ShopView(UUID id, String name, @Nullable String owner, boolean buying, @Nullable List<Trade> trades) {

    /**
     * Ce qu'on y échange. Les prix se comparent entre deux échanges de même clé.
     *
     * @param key l'objet et la monnaie
     * @param item ce qu'on y trouve, ou ce qu'elle achète
     * @param amount combien d'objets pour ce prix
     */
    public record Trade(String key, String item, int amount, int price, String currency, boolean inStock) {

        double unitPrice() {
            return (double) price / amount;
        }
    }
}
