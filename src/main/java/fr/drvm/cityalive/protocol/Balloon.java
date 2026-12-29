package fr.drvm.cityalive.protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import fr.drvm.cityalive.bubble.BubbleShape;
import fr.drvm.cityalive.bubble.BubbleShape.Piece;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.VecDelta;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** La bulle d'un passant : quelques affichages de texte, qui n'existent eux aussi que chez les joueurs. */
public final class Balloon {

    /** Assez pour tous les morceaux d'une {@link BubbleShape}. */
    private static final int PIECES = 4;
    /** Ticks que met la bulle à se déplier. */
    private static final int UNFOLDING = 3;
    private static final float FOLDED = 0.01f;

    private record Part(TextDisplay model, UUID uuid) {
    }

    private final List<Part> parts;
    private final int[] ids;
    /** Où elle est chez ceux qui la lisent, dans l'unité des déplacements. */
    private long x;
    private long z;

    public Balloon(World world) {
        Location nowhere = new Location(world, 0, 0, 0);
        parts = IntStream.range(0, PIECES).mapToObj(_ -> {
            TextDisplay model = world.createEntity(nowhere, TextDisplay.class);
            model.setBillboard(Display.Billboard.CENTER);
            // Lisible de nuit comme de jour.
            model.setBrightness(new Display.Brightness(15, 15));
            // Le texte arrive déjà coupé en lignes.
            model.setLineWidth(Integer.MAX_VALUE);
            model.setAlignment(TextDisplay.TextAlignment.LEFT);
            // Zéro ne serait pas envoyé, et la bulle apparaîtrait dépliée.
            model.setInterpolationDelay(1);
            model.setInterpolationDuration(UNFOLDING);
            model.setTeleportDuration(Puppet.GLIDE);
            return new Part(model, UUID.randomUUID());
        }).toList();
        ids = parts.stream().mapToInt(part -> part.model().getEntityId()).toArray();
    }

    /** Une bulle prête à être montrée à plusieurs joueurs. */
    public final class Opening {

        private final List<Packet<? super ClientGamePacketListener>> folded = new ArrayList<>();
        private final List<Packet<? super ClientGamePacketListener>> unfolded = new ArrayList<>();

        private Opening(double x, double y, double z, BubbleShape shape, TextColor background, TextColor text) {
            for (int i = 0; i < shape.pieces().size(); i++) {
                Part part = parts.get(i);
                Piece piece = shape.pieces().get(i);
                boolean plain = piece.kind() == BubbleShape.Kind.BACKGROUND;
                part.model().text(Component.text(piece.text(), piece.kind() == BubbleShape.Kind.TEXT ? text : background));
                part.model().setBackgroundColor(plain ? Color.fromRGB(background.value()) : Color.fromARGB(0));
                folded.add(new ClientboundAddEntityPacket(ids[i], part.uuid(), x, y + BubbleShape.MOUTH, z, 0, 0, EntityTypes.TEXT_DISPLAY, 0,
                        Vec3.ZERO, 0));
                part.model().setTransformation(transformation(piece.x() / 4, 0, piece.z(), FOLDED, FOLDED));
                folded.add(new ClientboundSetEntityDataPacket(ids[i], values(part)));
                part.model().setTransformation(transformation(piece.x(), piece.y() - BubbleShape.MOUTH, piece.z(),
                        (float) piece.scaleX(), (float) piece.scaleY()));
                unfolded.add(new ClientboundSetEntityDataPacket(ids[i], values(part)));
            }
        }

        public void show(Outbox viewer) {
            folded.forEach(viewer::add);
        }

        /** À envoyer un peu après {@link #show}. */
        public void unfold(Outbox viewer) {
            unfolded.forEach(viewer::add);
        }
    }

    public Opening open(double x, double y, double z, BubbleShape shape, TextColor background, TextColor text) {
        this.x = Math.round(x * Puppet.UNITS);
        this.z = Math.round(z * Puppet.UNITS);
        return new Opening(x, y, z, shape, background, text);
    }

    /** Glisse jusque-là, sans rien envoyer si elle y est déjà. */
    public void follow(Iterable<? extends Outbox> readers, double x, double z) {
        long nextX = Math.round(x * Puppet.UNITS);
        long nextZ = Math.round(z * Puppet.UNITS);
        if (nextX == this.x && nextZ == this.z) {
            return;
        }
        VecDelta step = new VecDelta.Linear((short) (nextX - this.x), (short) 0, (short) (nextZ - this.z));
        this.x = nextX;
        this.z = nextZ;
        for (Outbox reader : readers) {
            for (int id : ids) {
                reader.add(new ClientboundMoveEntityPacket.Pos(id, step, false));
            }
        }
    }

    public void close(Outbox viewer) {
        viewer.add(new ClientboundRemoveEntitiesPacket(ids));
    }

    private static Transformation transformation(double x, double y, double z, float scaleX, float scaleY) {
        return new Transformation(new Vector3f((float) x, (float) y, (float) z), new Quaternionf(),
                new Vector3f(scaleX, scaleY, 1), new Quaternionf());
    }

    private static List<SynchedEntityData.DataValue<?>> values(Part part) {
        List<SynchedEntityData.DataValue<?>> values =
                ((CraftEntity) part.model()).getHandle().getEntityData().getNonDefaultValues();
        return values == null ? List.of() : values;
    }
}
