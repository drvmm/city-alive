package fr.drvm.cityalive.shop;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** D'où l'on apprend ce qui se passe dans les boutiques. */
public interface ShopSource extends AutoCloseable {

    /**
     * @param present toutes les boutiques connues ; les autres n'existent plus, ou ne se montrent plus
     * @param changed celles à relire
     */
    record Update(Set<UUID> present, List<ShopView> changed) {
    }

    /** Son nom : en changer fait repartir le registre de zéro, sans annoncer toutes les boutiques. */
    String name();

    /** Vrai si {@link #read} a quelque chose de neuf. Appelé souvent : ne coûte rien. */
    boolean changed();

    Update read();

    @Override
    default void close() {
    }
}
