package fr.drvm.cityalive.rumor;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

/**
 * Une rumeur. Les heures sont en millisecondes, comme {@link System#currentTimeMillis}.
 *
 * @param shop la boutique dont elle parle, si elle en vient
 * @param author le joueur ou le membre du staff qui l'a lancée ; jamais montré sans permission
 * @param startsAt quand les passants commencent à la raconter ; sans valeur tant qu'elle attend une validation
 * @param payment ce qu'elle a coûté à son auteur
 */
public record Rumor(
        UUID id,
        String text,
        RumorSource source,
        @Nullable UUID shop,
        @Nullable UUID author,
        @Nullable String authorName,
        long createdAt,
        boolean pending,
        long startsAt,
        long endsAt,
        @Nullable Payment payment
) {

    /** @param currency nom de l'objet, comme EMERALD */
    public record Payment(String currency, int amount) {
    }

    public static Rumor fromShop(String text, UUID shop, long now) {
        return new Rumor(UUID.randomUUID(), text, RumorSource.SHOPS, shop, null, null, now, true, 0, 0, null);
    }

    public static Rumor from(RumorSource source, String text, @Nullable UUID author, String authorName, long now,
            @Nullable Payment payment) {
        return new Rumor(UUID.randomUUID(), text, source, null, author, authorName, now, true, 0, 0, payment);
    }

    Rumor accepted(String corrected, long starts, long ends) {
        return new Rumor(id, corrected, source, shop, author, authorName, createdAt, false, starts, ends, payment);
    }

    public boolean circulates(long now) {
        return !pending && startsAt <= now && now < endsAt;
    }

    /** Assez court pour être recopié dans une commande. */
    public String reference() {
        return id.toString().substring(0, 6);
    }
}
