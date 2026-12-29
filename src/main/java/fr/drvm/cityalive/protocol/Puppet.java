package fr.drvm.cityalive.protocol;

import java.util.List;
import java.util.UUID;

import fr.drvm.cityalive.skin.Skin;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.text.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.VecDelta;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.entity.CraftMannequin;
import org.bukkit.entity.Mannequin;
import org.jspecify.annotations.Nullable;

/**
 * Un passant, tel que le jeu des joueurs le connaît. Le serveur, lui, n'a aucune entité.
 *
 * <p>Un même paquet sert à tous ceux qui le regardent.
 */
public final class Puppet {

    /** Ticks que met le jeu à faire glisser un personnage d'une position à l'autre ; ensuite, il s'arrête. */
    public static final int GLIDE = 2;
    /** Précision des déplacements dans le protocole : 1/4096 de bloc. */
    static final double UNITS = 4096;

    private final UUID uuid = UUID.randomUUID();
    /** Jamais ajouté au monde : il sert à fabriquer les paquets qui demandent une entité. */
    private final net.minecraft.world.entity.decoration.Mannequin model;
    private final int id;
    private List<SynchedEntityData.DataValue<?>> looks = List.of();

    private long x;
    private long y;
    private long z;
    private byte yaw;
    private byte pitch;
    private byte headYaw;

    public Puppet(World world) {
        model = ((CraftMannequin) world.createEntity(new Location(world, 0, 0, 0), Mannequin.class)).getHandle();
        id = model.getId();
    }

    public int id() {
        return id;
    }

    /** Pour l'équipe qui empêche les passants de pousser les joueurs. */
    UUID uuid() {
        return uuid;
    }

    /** @param name null pour ne rien afficher au-dessus de sa tête */
    public void dress(@Nullable Component name, Skin skin) {
        Mannequin mannequin = (Mannequin) model.getBukkitEntity();
        ResolvableProfile.Builder profile = ResolvableProfile.resolvableProfile();
        skin.applyTo(profile);
        mannequin.setProfile(profile.build());
        mannequin.setDescription(null);
        mannequin.setImmovable(true);
        mannequin.customName(name);
        mannequin.setCustomNameVisible(name != null);
        // Le nom d'un joueur accroupi ne se voit pas à travers les murs. La pose, elle, reste celle d'un passant debout.
        model.setShiftKeyDown(true);
        List<SynchedEntityData.DataValue<?>> values = model.getEntityData().getNonDefaultValues();
        looks = values == null ? List.of() : List.copyOf(values);
    }

    /** Le pose quelque part avant de le montrer. */
    public void place(double x, double y, double z, float yaw) {
        this.x = Math.round(x * UNITS);
        this.y = Math.round(y * UNITS);
        this.z = Math.round(z * UNITS);
        this.yaw = Mth.packDegrees(yaw);
        headYaw = this.yaw;
        pitch = 0;
    }

    public void show(Outbox viewer) {
        viewer.add(new ClientboundAddEntityPacket(id, uuid, x / UNITS, y / UNITS, z / UNITS, Mth.unpackDegrees(pitch),
                Mth.unpackDegrees(yaw), EntityTypes.MANNEQUIN, 0, Vec3.ZERO, Mth.unpackDegrees(headYaw)));
        viewer.add(new ClientboundSetEntityDataPacket(id, looks));
    }

    public void hide(Outbox viewer) {
        viewer.add(new ClientboundRemoveEntitiesPacket(id));
    }

    /**
     * Va là et regarde là, le temps d'un pas ; n'envoie rien si rien ne change. Le jeu tourne le corps de lui-même,
     * dans le sens de la marche ou pour suivre la tête.
     */
    public void move(Iterable<? extends Outbox> viewers, double x, double y, double z, float yaw, float pitch) {
        long nextX = Math.round(x * UNITS);
        long nextY = Math.round(y * UNITS);
        long nextZ = Math.round(z * UNITS);
        byte turned = Mth.packDegrees(yaw);
        byte tilted = Mth.packDegrees(pitch);
        boolean moves = nextX != this.x || nextY != this.y || nextZ != this.z;
        boolean turns = turned != this.yaw || tilted != this.pitch;
        VecDelta step = new VecDelta.Linear((short) (nextX - this.x), (short) (nextY - this.y), (short) (nextZ - this.z));
        this.x = nextX;
        this.y = nextY;
        this.z = nextZ;
        this.yaw = turned;
        this.pitch = tilted;
        if (moves && turns) {
            send(viewers, new ClientboundMoveEntityPacket.PosRot(id, step, turned, tilted, true));
        } else if (moves) {
            send(viewers, new ClientboundMoveEntityPacket.Pos(id, step, true));
        } else if (turns) {
            send(viewers, new ClientboundMoveEntityPacket.Rot(id, turned, tilted, true));
        }
        turnHead(viewers, turned);
    }

    private void turnHead(Iterable<? extends Outbox> viewers, byte turned) {
        if (turned != headYaw) {
            headYaw = turned;
            send(viewers, new ClientboundRotateHeadPacket(model, turned));
        }
    }

    private static void send(Iterable<? extends Outbox> viewers, Packet<? super ClientGamePacketListener> packet) {
        for (Outbox viewer : viewers) {
            viewer.add(packet);
        }
    }
}
