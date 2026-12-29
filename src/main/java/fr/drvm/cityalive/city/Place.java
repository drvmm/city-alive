package fr.drvm.cityalive.city;

import org.bukkit.Location;

/** Un endroit où un passant peut se tenir, et la direction dans laquelle il regarde. */
public record Place(String world, double x, double y, double z, float yaw) {

    public static Place of(Location location) {
        return new Place(location.getWorld().getName(), round(location.getX()), round(location.getY()),
                round(location.getZ()), Math.round(location.getYaw()));
    }

    /** Au centième : npcs.yml et zones.yml restent lisibles. */
    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
