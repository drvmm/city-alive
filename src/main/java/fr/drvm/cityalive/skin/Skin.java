package fr.drvm.cityalive.skin;

import java.util.List;

import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;
import org.bukkit.profile.PlayerTextures;

/** L'apparence d'un passant. */
public sealed interface Skin {

    void applyTo(ResolvableProfile.Builder profile);

    /** Un skin signé par Mojang, tel que SkinsRestorer le garde. */
    record Signed(String value, String signature) implements Skin {

        @Override
        public void applyTo(ResolvableProfile.Builder profile) {
            profile.addProperty(new ProfileProperty("textures", value, signature));
        }
    }

    /** Un des personnages que Minecraft donne aux joueurs sans skin. Il est déjà dans le jeu, rien à télécharger. */
    record Basic(String character, boolean slim) implements Skin {

        private static final List<String> CHARACTERS =
                List.of("alex", "ari", "efe", "kai", "makena", "noor", "steve", "sunny", "zuri");

        /** Toujours le même pour un passant donné. */
        public static Basic of(String npc) {
            int draw = Math.floorMod(npc.hashCode() * 31, CHARACTERS.size() * 2);
            return new Basic(CHARACTERS.get(draw / 2), draw % 2 == 0);
        }

        @Override
        public void applyTo(ResolvableProfile.Builder profile) {
            profile.skinPatch(patch -> patch
                    .body(Key.key("entity/player/" + (slim ? "slim" : "wide") + "/" + character))
                    .model(slim ? PlayerTextures.SkinModel.SLIM : PlayerTextures.SkinModel.CLASSIC));
        }
    }
}
