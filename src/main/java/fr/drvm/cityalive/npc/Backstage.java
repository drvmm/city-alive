package fr.drvm.cityalive.npc;

import java.util.Collection;

/**
 * Les coulisses : là où un passant entre en scène et en sort sans que personne ne le voie.
 *
 * <p>Le jeu ne dit pas au serveur qu'un joueur est en vue F5, et se retourner ne prend qu'un instant : un endroit
 * n'est caché que si des murs le masquent à toutes les caméras possibles, de quelque côté que le joueur regarde.
 */
final class Backstage {

    /** Regards suivis par recherche, tous joueurs compris : au-delà, la suite attend la recherche suivante. */
    private static final int GLANCES = 1000;
    /** De plus près, un pas de côté suffit pour voir derrière un mur. */
    private static final double TOO_CLOSE = 8;
    /** Un passant, bras et marge compris : ce qu'il faut cacher. */
    private static final double HALF_WIDTH = 0.6;
    /** Des pieds au nom affiché au-dessus de la tête : un muret, une fenêtre ou un étal n'en cachent qu'une partie. */
    private static final double[] HEIGHTS = {2.5, 1.7, 0.9, 0.1};

    /** Sans discrétion, un passant apparaît n'importe où à partir de cette distance. */
    private static final double UNDISCREET = 16;

    private final Sightline.Walls walls;
    private final boolean discreet;
    private int glances = GLANCES;

    Backstage(Sightline.Walls walls, boolean discreet) {
        this.walls = walls;
        this.discreet = discreet;
    }

    boolean hidesFromAll(Collection<Visitor> visitors, double x, double y, double z) {
        for (Visitor visitor : visitors) {
            if (!hidesFrom(visitor, x, y, z)) {
                return false;
            }
        }
        return true;
    }

    /** Vrai si ce joueur ne peut pas voir quelqu'un debout ici, ou s'il vient d'arriver et découvre la ville. */
    boolean hidesFrom(Visitor visitor, double x, double y, double z) {
        double distance = visitor.distanceSquared(x, y, z);
        if (visitor.newcomer() || distance >= visitor.horizon() * visitor.horizon()) {
            return true;
        }
        if (!discreet) {
            return distance >= UNDISCREET * UNDISCREET;
        }
        if (distance < TOO_CLOSE * TOO_CLOSE) {
            return false;
        }
        for (Visitor.Camera camera : visitor.cameras(walls)) {
            if (!hidesFrom(camera, x, y, z)) {
                return false;
            }
        }
        return true;
    }

    private boolean hidesFrom(Visitor.Camera camera, double x, double y, double z) {
        double dx = x - camera.x();
        double dz = z - camera.z();
        double away = Math.max(1e-6, Math.hypot(dx, dz));
        double sideX = -dz / away * HALF_WIDTH;
        double sideZ = dx / away * HALF_WIDTH;
        for (double height : HEIGHTS) {
            if (!masked(camera, x + sideX, y + height, z + sideZ) || !masked(camera, x - sideX, y + height, z - sideZ)) {
                return false;
            }
        }
        return true;
    }

    private boolean masked(Visitor.Camera camera, double x, double y, double z) {
        return --glances >= 0 && Sightline.reach(walls, camera.x(), camera.y(), camera.z(), x, y, z) < 1;
    }
}
