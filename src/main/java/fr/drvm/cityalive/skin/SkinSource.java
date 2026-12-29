package fr.drvm.cityalive.skin;

import java.util.Optional;

/** Où chercher un skin d'après son nom. */
@FunctionalInterface
interface SkinSource {

    /** Peut prendre du temps, ou aller le demander à Mojang : jamais sur le fil du serveur. */
    Optional<Skin.Signed> find(String name) throws Exception;
}
