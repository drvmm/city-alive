package fr.drvm.cityalive.npc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import fr.drvm.cityalive.config.Settings;
import fr.drvm.cityalive.path.PathPoint;
import fr.drvm.cityalive.protocol.Outbox;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Un joueur en ville, et ce que les passants savent de lui. */
final class Visitor extends Outbox {

    /** D'où ses yeux, ou la caméra de la vue F5, peuvent regarder. */
    record Camera(double x, double y, double z) {
    }

    /** Recul de la caméra en vue F5. */
    private static final double CAMERA_DISTANCE = 4;
    /** Un passant est envoyé au joueur un peu avant que son jeu ne le dessine. */
    private static final int MARGIN = 16;
    /** Où il sera dans ce nombre de ticks, le temps que le passant arrive à l'écran. */
    private static final int FORESIGHT = 10;
    private static final double LONGEST_STRIDE = 8;

    private final Player player;
    private final Settings.Npcs distances;
    /** Où il était à la dernière recherche. */
    private final Location location;
    /** Où il est en ce moment. */
    private double x;
    private double y;
    private double z;
    /** Où il était au dernier pas des passants, et ce qu'il a parcouru pendant ce pas. */
    private double trackX;
    private double trackZ;
    private double strideX;
    private double strideZ;
    private double lookX;
    private double lookY;
    private double lookZ;
    private boolean noticeable;
    private double horizon;
    private double motionX;
    private double motionY;
    private double motionZ;
    private int observedAt;
    private @Nullable List<Camera> cameras;

    /** Vrai tant qu'il découvre les lieux : les premiers passants arrivent chez lui avec le décor. */
    private boolean newcomer;
    /** Passants autour de lui. */
    private int neighbours;
    /** Tick avant lequel aucun passant ne l'aborde. */
    private int talkAgainAt;

    Visitor(Player player, Settings.Npcs distances, boolean newcomer, int now) {
        super(player);
        this.player = player;
        this.distances = distances;
        this.newcomer = newcomer;
        location = player.getLocation();
        observedAt = now - 1;
        observe(now);
    }

    Player player() {
        return player;
    }

    UUID id() {
        return player.getUniqueId();
    }

    /** Relit où il est et ce qu'il regarde. */
    void observe(int now) {
        if (now == observedAt) {
            return;
        }
        double pace = (double) FORESIGHT / (now - observedAt);
        motionX = location.getX();
        motionY = location.getY();
        motionZ = location.getZ();
        player.getLocation(location);
        motionX = (location.getX() - motionX) * pace;
        motionY = (location.getY() - motionY) * pace;
        motionZ = (location.getZ() - motionZ) * pace;
        observedAt = now;
        locate();
        double yaw = Math.toRadians(location.getYaw());
        double pitch = Math.toRadians(location.getPitch());
        lookX = -Math.sin(yaw) * Math.cos(pitch);
        lookY = -Math.sin(pitch);
        lookZ = Math.cos(yaw) * Math.cos(pitch);
        horizon = horizon(Math.min(player.getClientViewDistance(), player.getViewDistance()));
        cameras = null;
        // « vanished » : convention des plugins qui cachent le staff.
        noticeable = player.getGameMode() != GameMode.SPECTATOR && !player.isInvisible() && !player.hasMetadata("vanished");
    }

    /** Relit seulement où il est, à chaque pas des passants : bien moins cher. */
    void follow() {
        locate();
        strideX = x - trackX;
        strideZ = z - trackZ;
        trackX = x;
        trackZ = z;
    }

    private void locate() {
        x = player.getX();
        y = player.getY();
        z = player.getZ();
    }

    double strideX() {
        return strideX;
    }

    double strideZ() {
        return strideZ;
    }

    /** La distance en blocs au-delà de laquelle le jeu ne dessine plus un personnage. */
    static double horizon(int viewDistance) {
        return 64 * Math.clamp(viewDistance / 8.0, 1, 2.5);
    }

    double horizon() {
        return horizon;
    }

    /** La distance à laquelle un passant existe chez lui, visible ou non. */
    double sight() {
        return distances.discreet() ? Math.max(horizon, distances.spawnDistance()) + MARGIN : distances.spawnDistance();
    }

    /** La distance au-delà de laquelle son jeu oublie un passant. */
    double farewell() {
        return distances.discreet() ? Math.max(distances.despawnDistance(), sight() + MARGIN) : distances.despawnDistance();
    }

    /**
     * Tous les points de vue possibles : ses yeux, là où ils seront dans un instant, et les deux caméras de la vue F5,
     * que le jeu avance jusqu'au premier mur.
     */
    List<Camera> cameras(Sightline.Walls walls) {
        if (cameras == null) {
            double x = location.getX();
            double y = eyeHeight();
            double z = location.getZ();
            cameras = new ArrayList<>(4);
            cameras.add(new Camera(x, y, z));
            double stride = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
            if (stride > 0.5) {
                cameras.add(camera(walls, x, y, z, motionX / stride, motionY / stride, motionZ / stride,
                        Math.min(stride, LONGEST_STRIDE)));
            }
            cameras.add(camera(walls, x, y, z, -lookX, -lookY, -lookZ, CAMERA_DISTANCE));
            cameras.add(camera(walls, x, y, z, lookX, lookY, lookZ, CAMERA_DISTANCE));
        }
        return cameras;
    }

    private static Camera camera(Sightline.Walls walls, double x, double y, double z,
            double directionX, double directionY, double directionZ, double distance) {
        double free = distance * Sightline.reach(walls, x, y, z,
                x + directionX * distance, y + directionY * distance, z + directionZ * distance);
        double away = free < distance ? Math.max(0, free - 0.1) : distance;
        return new Camera(x + directionX * away, y + directionY * away, z + directionZ * away);
    }

    /** L'endroit à cette distance devant lui. */
    PathPoint ahead(double distance) {
        double yaw = Math.toRadians(location.getYaw());
        return new PathPoint(location.getX() - Math.sin(yaw) * distance, location.getY(),
                location.getZ() + Math.cos(yaw) * distance, 0);
    }

    double x() {
        return x;
    }

    double y() {
        return y;
    }

    double z() {
        return z;
    }

    double eyeHeight() {
        return y + player.getEyeHeight();
    }

    double distanceSquared(double x, double y, double z) {
        double dx = x - this.x;
        double dy = y - this.y;
        double dz = z - this.z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** Vrai si cet endroit est devant lui. */
    boolean faces(double x, double z) {
        return (x - this.x) * lookX + (z - this.z) * lookZ > 0;
    }

    boolean sees(World world, double x, double y, double z) {
        return player.hasLineOfSight(new Location(world, x, y, z));
    }

    /** Faux pour un spectateur ou un membre du staff caché : aucun passant ne doit trahir sa présence. */
    boolean noticeable() {
        return noticeable;
    }

    /** Vrai si un passant peut lui adresser la parole. */
    boolean canBeApproached(int now) {
        return noticeable && now >= talkAgainAt;
    }

    void leaveAlone(int until) {
        talkAgainAt = Math.max(talkAgainAt, until);
    }

    boolean newcomer() {
        return newcomer;
    }

    /** Il vient d'être téléporté : tout est nouveau autour de lui. */
    void land() {
        newcomer = true;
    }

    void settled() {
        newcomer = false;
    }

    int neighbours() {
        return neighbours;
    }

    void countNeighbour() {
        neighbours++;
    }

    void forgetNeighbours() {
        neighbours = 0;
    }
}
