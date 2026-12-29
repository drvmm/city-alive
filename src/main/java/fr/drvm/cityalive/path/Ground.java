package fr.drvm.cityalive.path;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/** Le sol des rues. */
public final class Ground {

    private Ground() {
    }

    /** La hauteur du sol sous un joueur, même s'il saute. */
    static @Nullable Double under(Location feet) {
        Location above = feet.clone().add(0, 0.2, 0);
        RayTraceResult hit = feet.getWorld().rayTraceBlocks(above, new Vector(0, -1, 0), 1.8, FluidCollisionMode.NEVER, true);
        return hit == null ? null : hit.getHitPosition().getY();
    }

    /** Vrai si l'on peut poser les pieds ici et y tenir debout, à peu près à cette hauteur. Ne charge aucun chunk. */
    public static boolean walkable(World world, double x, double ground, double z) {
        if (!world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) {
            return false;
        }
        Location spot = new Location(world, x, ground + 0.1, z);
        Block feet = spot.getBlock();
        if (!feet.isPassable() || feet.isLiquid() || !spot.clone().add(0, 1, 0).getBlock().isPassable()) {
            return false;
        }
        Double floor = under(spot);
        return floor != null && Math.abs(floor - ground) < 0.3;
    }
}
