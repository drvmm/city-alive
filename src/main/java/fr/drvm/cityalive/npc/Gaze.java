package fr.drvm.cityalive.npc;

import org.bukkit.Location;

/** La direction où regarde un passant. Il s'y tourne peu à peu, jamais d'un coup. */
final class Gaze {

    /** Degrés tournés en un pas : un demi-tour prend les trois quarts d'une seconde. */
    static final float TURN = 24;
    private static final float TILT = 12;

    private float yaw;
    private float pitch;
    private float targetYaw;
    private float targetPitch;

    /** Regarde là d'emblée : personne ne le voyait encore. */
    void start(float yaw) {
        this.yaw = yaw;
        pitch = 0;
        toward(yaw, 0);
    }

    void toward(float yaw, float pitch) {
        targetYaw = yaw;
        targetPitch = pitch;
    }

    void turn() {
        yaw = Location.normalizeYaw(yaw + Math.clamp(Location.normalizeYaw(targetYaw - yaw), -TURN, TURN));
        pitch += Math.clamp(targetPitch - pitch, -TILT, TILT);
    }

    /** Vrai si cette direction est dans son dos : il doit d'abord se retourner, sinon il marcherait à reculons. */
    boolean turnsBackOn(float direction) {
        return Math.abs(Location.normalizeYaw(direction - yaw)) > 90;
    }

    float yaw() {
        return yaw;
    }

    float pitch() {
        return pitch;
    }
}
