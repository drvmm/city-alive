package fr.drvm.cityalive.skin;

import java.util.Optional;

import net.skinsrestorer.api.SkinsRestorer;
import net.skinsrestorer.api.SkinsRestorerProvider;
import net.skinsrestorer.api.exception.DataRequestException;
import net.skinsrestorer.api.exception.MineSkinException;
import net.skinsrestorer.api.property.InputDataResult;
import net.skinsrestorer.api.property.SkinProperty;

/** Les skins connus de SkinsRestorer. À ne charger que si le plugin est là. */
final class SkinsRestorerSkins implements SkinSource {

    private final SkinsRestorer skins = SkinsRestorerProvider.get();

    @Override
    public Optional<Skin.Signed> find(String name) throws DataRequestException, MineSkinException {
        Optional<InputDataResult> known = skins.getSkinStorage().findSkinData(name);
        if (known.isEmpty()) {
            known = skins.getSkinStorage().findOrCreateSkinData(name);
        }
        return known.map(InputDataResult::getProperty).map(SkinsRestorerSkins::signed);
    }

    private static Skin.Signed signed(SkinProperty property) {
        return new Skin.Signed(property.getValue(), property.getSignature());
    }
}
