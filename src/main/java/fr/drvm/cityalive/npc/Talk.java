package fr.drvm.cityalive.npc;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.drvm.cityalive.bubble.BubbleShape;
import fr.drvm.cityalive.bubble.BubbleShape.Side;
import fr.drvm.cityalive.bubble.BubbleText;
import fr.drvm.cityalive.config.Settings.Bubbles;
import fr.drvm.cityalive.protocol.Balloon;
import fr.drvm.cityalive.rumor.Rumor;
import org.bukkit.World;
import org.jspecify.annotations.Nullable;

/** Une conversation : une bulle à la fois, dite par un passant arrêté. */
final class Talk {

    /** @param rumor ce qu'on apprend en lisant cette bulle */
    record Line(Citizen speaker, String text, int ticks, @Nullable Rumor rumor) {
    }

    private final World world;
    private final Bubbles look;
    private final List<Citizen> speakers;
    /** Le joueur à qui on parle ; null si des passants bavardent entre eux. */
    private final @Nullable Visitor listener;
    /** Ce qu'un clic droit fait raconter en entier. */
    private @Nullable Rumor secret;

    private final Deque<Line> lines = new ArrayDeque<>();
    private @Nullable Line current;
    private final Map<Visitor, Balloon.Opening> readers = new HashMap<>();
    private boolean folded;
    private int endsAt;

    Talk(World world, Bubbles look, List<Citizen> speakers, @Nullable Visitor listener, @Nullable Rumor secret) {
        this.world = world;
        this.look = look;
        this.speakers = speakers;
        this.listener = listener;
        this.secret = secret;
        speakers.forEach(speaker -> speaker.join(this));
    }

    void then(Line line) {
        if (!line.text().isBlank()) {
            lines.add(line);
        }
    }

    List<Citizen> speakers() {
        return speakers;
    }

    /** @return la rumeur que ce clic fait raconter, null s'il n'y a rien à ajouter */
    @Nullable Rumor press() {
        Rumor revealed = secret;
        secret = null;
        if (revealed != null) {
            lines.clear();
            endsAt = 0;
        }
        return revealed;
    }

    void lookAtEachOther() {
        for (int i = 0; i < speakers.size(); i++) {
            if (listener != null) {
                speakers.get(i).lookAt(listener);
            } else {
                speakers.get(i).lookAt(speakers.get((i + 1) % speakers.size()));
            }
        }
    }

    /**
     * Déplie la bulle, ou passe à la suivante.
     *
     * @return les lecteurs d'une bulle qui vient de s'ouvrir, ou null
     */
    @Nullable Line advance(int now) {
        if (folded) {
            folded = false;
            readers.forEach((reader, opening) -> opening.unfold(reader));
        }
        if (now < endsAt) {
            return null;
        }
        closeBubble();
        current = lines.poll();
        if (current == null) {
            end();
            return null;
        }
        endsAt = now + current.ticks();
        openBubble(current);
        return current;
    }

    boolean over() {
        return speakers.getFirst().talk() != this;
    }

    Iterable<Visitor> readers() {
        return readers.keySet();
    }

    private void openBubble(Line line) {
        Citizen speaker = line.speaker();
        BubbleText text = BubbleText.wrap(line.text(), look.lineWidth());
        double reach = BubbleShape.reach(text, look.size());
        Map<Side, Balloon.Opening> openings = new EnumMap<>(Side.class);
        for (Visitor viewer : speaker.viewers()) {
            if (viewer.distanceSquared(speaker.x(), speaker.y(), speaker.z()) > look.distance() * look.distance()) {
                continue;
            }
            Balloon.Opening opening = openings.computeIfAbsent(side(speaker, viewer, reach), side ->
                    speaker.balloon().open(speaker.x(), speaker.y(), speaker.z(),
                            BubbleShape.of(text, look.size(), side), look.background(), look.text()));
            opening.show(viewer);
            readers.put(viewer, opening);
        }
        folded = true;
    }

    /** La bulle suit celui qui parle quand il s'écarte pour laisser passer quelqu'un. */
    void follow(Citizen speaker) {
        if (current != null && current.speaker() == speaker) {
            speaker.balloon().follow(readers.keySet(), speaker.x(), speaker.z());
        }
    }

    private void closeBubble() {
        if (current != null) {
            Balloon balloon = current.speaker().balloon();
            readers.keySet().forEach(balloon::close);
        }
        readers.clear();
        current = null;
    }

    void leave(Visitor visitor) {
        if (readers.remove(visitor) != null && current != null) {
            current.speaker().balloon().close(visitor);
        }
    }

    void end() {
        closeBubble();
        lines.clear();
        speakers.forEach(speaker -> speaker.join(null));
    }

    /** Le côté où la bulle ne disparaît ni dans un mur ni derrière un voisin, vu par ce joueur. */
    private Side side(Citizen speaker, Visitor viewer, double reach) {
        if (!look.beside()) {
            return Side.ABOVE;
        }
        double towardX = speaker.x() - viewer.x();
        double towardZ = speaker.z() - viewer.z();
        double distance = Math.hypot(towardX, towardZ);
        if (distance < 1e-3) {
            return Side.ABOVE;
        }
        double rightX = -towardZ / distance;
        double rightZ = towardX / distance;
        Side side = clearOfNeighbours(speaker, rightX, rightZ);
        double way = side == Side.RIGHT ? 1 : -1;
        if (free(speaker, way * rightX, way * rightZ, reach)) {
            return side;
        }
        if (free(speaker, -way * rightX, -way * rightZ, reach)) {
            return side == Side.RIGHT ? Side.LEFT : Side.RIGHT;
        }
        return Side.ABOVE;
    }

    /** Le côté opposé à ceux avec qui il discute : la bulle ne passe pas derrière eux. */
    private Side clearOfNeighbours(Citizen speaker, double rightX, double rightZ) {
        double crowding = 0;
        for (Citizen other : speakers) {
            crowding += (other.x() - speaker.x()) * rightX + (other.z() - speaker.z()) * rightZ;
        }
        return crowding > 0 ? Side.LEFT : Side.RIGHT;
    }

    private boolean free(Citizen speaker, double directionX, double directionZ, double reach) {
        for (double distance = 0.5; distance < reach + 0.5; distance += 0.5) {
            double along = Math.min(distance, reach);
            int x = (int) Math.floor(speaker.x() + directionX * along);
            int z = (int) Math.floor(speaker.z() + directionZ * along);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }
            for (double height = 1.1; height < 2; height += 0.8) {
                if (!world.getBlockAt(x, (int) Math.floor(speaker.y() + height), z).isPassable()) {
                    return false;
                }
            }
        }
        return true;
    }
}
