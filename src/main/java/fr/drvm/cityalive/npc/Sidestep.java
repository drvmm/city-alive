package fr.drvm.cityalive.npc;

/**
 * Le pas de côté d'un passant : un petit écart à sa route pour contourner quelqu'un ou se laisser bousculer, qu'il
 * rattrape une fois la voie libre. Il ne quitte donc jamais vraiment ni sa rue, ni son poste.
 */
final class Sidestep {

    /** Dit si l'on peut tenir debout à cet écart de sa route. */
    @FunctionalInterface
    interface Floor {

        boolean walkable(double asideX, double asideZ);
    }

    /** Largeur d'un personnage : de plus près, ils se touchent. */
    static final double WIDTH = 0.6;
    /** Écart maximal : de quoi contourner quelqu'un. */
    static final double WIDEST = 0.75;
    /** Place laissée à celui que l'on contourne. */
    private static final double BERTH = 0.7;
    /** Il voit venir ceux qui sont devant lui à cette distance. */
    static final double FORESIGHT = 3;
    /** Il attend que l'on se soit éloigné d'autant avant de reprendre sa place. */
    private static final double ELBOWROOM = 1.8;

    /** Il laisse passer celui qui lui arrive dessus dans moins de tant de pas. */
    private static final double REFLEX = 6;
    /** En dessous, par pas, l'autre ne vient pas vraiment vers lui. */
    private static final double CREEP = 0.1;

    /** Écart gagné ou rattrapé à chaque pas : en marchant, bousculé, puis une fois la voie libre. */
    private static final double DODGE = 0.12;
    private static final double SHOVE = 0.24;
    private static final double RETURN = 0.04;
    private static final double SHOULDER = 0.3;

    private double x;
    private double z;
    private double pushX;
    private double pushZ;
    private boolean crowded;

    double x() {
        return x;
    }

    double z() {
        return z;
    }

    /** Écarte sans racine carrée tous ceux qui sont trop loin pour compter : presque tout le monde, à chaque pas. */
    static boolean near(double awayX, double awayZ) {
        return awayX * awayX + awayZ * awayZ < FORESIGHT * FORESIGHT;
    }

    /**
     * Tient compte de quelqu'un, à cette distance de lui.
     *
     * @param walkX direction de sa marche, de longueur 1, ou 0 s'il reste sur place
     */
    void avoid(double awayX, double awayZ, double walkX, double walkZ) {
        double distance = Math.hypot(awayX, awayZ);
        if (distance >= FORESIGHT) {
            return;
        }
        crowded |= distance < ELBOWROOM;
        if (distance > 0 && distance < WIDTH) {
            double push = Math.min(SHOVE, WIDTH - distance) / distance;
            pushX -= awayX * push;
            pushZ -= awayZ * push;
        }
        if (awayX * walkX + awayZ * walkZ > 0) {
            dodge(awayX, awayZ, walkX, walkZ, DODGE);
        }
    }

    /**
     * Se range si quelqu'un, à cette distance de lui, va lui rentrer dedans.
     *
     * @param closingX ce que l'un gagne sur l'autre à chaque pas
     */
    void letPass(double awayX, double awayZ, double closingX, double closingZ) {
        double speed = Math.hypot(closingX, closingZ);
        if (speed < CREEP || Math.hypot(awayX, awayZ) >= FORESIGHT) {
            return;
        }
        double towardX = closingX / speed;
        double towardZ = closingZ / speed;
        double ahead = awayX * towardX + awayZ * towardZ;
        if (ahead > 0 && ahead < REFLEX * speed) {
            dodge(awayX, awayZ, towardX, towardZ, SHOVE);
        }
    }

    /** S'écarte de la ligne droite qui les ferait se toucher. */
    private void dodge(double awayX, double awayZ, double towardX, double towardZ, double fastest) {
        double right = awayZ * towardX - awayX * towardZ;
        if (Math.abs(right) > BERTH + RETURN) {
            return;
        }
        crowded = true;
        // Face à face, chacun passe à sa droite.
        double side = right > 0.05 ? -1 : 1;
        double dodge = Math.clamp(BERTH - Math.abs(right), 0, fastest) * side;
        pushX -= towardZ * dodge;
        pushZ += towardX * dodge;
    }

    /** Fait le pas, une fois tout le monde pris en compte. */
    void step(Floor floor) {
        double push = Math.hypot(pushX, pushZ);
        if (push > 0) {
            double kept = Math.min(1, SHOVE / push);
            x += pushX * kept;
            z += pushZ * kept;
            double aside = Math.hypot(x, z);
            if (aside > WIDEST) {
                shrink(aside - WIDEST);
            }
        } else if (!crowded) {
            shrink(RETURN);
        }
        double aside = Math.hypot(x, z);
        if (aside > 0) {
            // Une épaule de plus : il ne frôle pas les murs.
            double reach = 1 + SHOULDER / aside;
            if (!floor.walkable(x * reach, z * reach)) {
                shrink(SHOVE);
            }
        }
        pushX = 0;
        pushZ = 0;
        crowded = false;
    }

    private void shrink(double by) {
        double aside = Math.hypot(x, z);
        double kept = aside <= by ? 0 : 1 - by / aside;
        x *= kept;
        z *= kept;
    }
}
