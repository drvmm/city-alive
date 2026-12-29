package fr.drvm.cityalive.protocol;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.jspecify.annotations.Nullable;

/**
 * Les blocs qui cachent ce qu'il y a derrière eux. Ne charge jamais un morceau de monde, et ne sert que le temps
 * d'un tick : il garde sous la main le dernier morceau lu.
 */
public final class Walls {

    private final ServerLevel level;
    private @Nullable LevelChunk chunk;
    private int chunkX = Integer.MIN_VALUE;
    private int chunkZ;

    public Walls(World world) {
        level = ((CraftWorld) world).getHandle();
    }

    /** Vrai pour un bloc plein et opaque ; le verre, les feuilles, les dalles et les escaliers laissent voir. */
    public boolean opaque(int x, int y, int z) {
        if (x >> 4 != chunkX || z >> 4 != chunkZ) {
            chunkX = x >> 4;
            chunkZ = z >> 4;
            chunk = level.getChunkIfLoaded(chunkX, chunkZ);
        }
        return chunk != null && !level.isOutsideBuildHeight(y) && chunk.getBlockState(x, y, z).isSolidRender();
    }
}
