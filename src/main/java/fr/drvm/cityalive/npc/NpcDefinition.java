package fr.drvm.cityalive.npc;

import org.jspecify.annotations.Nullable;

/**
 * Un passant, tel que le staff l'a créé.
 *
 * @param id son nom dans les commandes et dans npcs.yml
 * @param name son nom affiché
 * @param skin un skin de SkinsRestorer ; null pour un skin de base de Minecraft
 * @param home le nom du lieu où il rentre la nuit
 */
public record NpcDefinition(String id, String name, @Nullable String skin, @Nullable String home, Behavior behavior) {

    public NpcDefinition withSkin(@Nullable String changed) {
        return new NpcDefinition(id, name, changed, home, behavior);
    }

    public NpcDefinition withHome(@Nullable String changed) {
        return new NpcDefinition(id, name, skin, changed, behavior);
    }

    public NpcDefinition withBehavior(Behavior changed) {
        return new NpcDefinition(id, name, skin, home, changed);
    }
}
