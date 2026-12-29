package fr.drvm.cityalive.npc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.random.RandomGenerator;

import fr.drvm.cityalive.config.Settings;
import fr.drvm.cityalive.rumor.Gossip;
import fr.drvm.cityalive.rumor.Rumor;
import org.bukkit.World;
import org.jspecify.annotations.Nullable;

/** Qui parle à qui dans un quartier. */
final class Talks {

    /** Une seule conversation à la fois dans ce rayon : les bulles ne se marchent pas dessus. */
    private static final int CORNER = 8;
    /** Distance à laquelle deux passants se croisent. */
    private static final double MEETING = 2.5;
    /** Portée d'un clic, avec de la marge pour le décalage du réseau. Plus loin, le jeu du joueur est modifié. */
    private static final double ARM = 8;
    /** Entre deux bavardages d'un même passant, et après une rencontre sans suite, en ticks. */
    private static final int AFTER_CHAT = 1200;
    private static final int AFTER_MEETING = 200;

    /** Temps de lecture, en ticks : au moins quatre secondes. */
    private static final int SHORTEST = 80;
    private static final double PER_LETTER = 1.2;

    private final World world;
    private final Settings settings;
    private final Gossip gossip;
    private final RandomGenerator random;
    private final List<Talk> open = new ArrayList<>();

    Talks(World world, Settings settings, Gossip gossip, RandomGenerator random) {
        this.world = world;
        this.settings = settings;
        this.gossip = gossip;
        this.random = random;
    }

    void advance(int now) {
        for (Talk talk : open) {
            Talk.Line said = talk.advance(now);
            if (said != null && said.rumor() != null) {
                talk.readers().forEach(reader -> gossip.heard(reader.id(), said.rumor()));
            }
        }
        open.removeIf(Talk::over);
    }

    /** Aborde les joueurs qui passent, et laisse bavarder les passants qui se croisent. */
    void listen(Collection<Visitor> visitors, List<Citizen> citizens, int now) {
        for (Visitor visitor : visitors) {
            visitor.observe(now);
            if (visitor.canBeApproached(now)) {
                approach(visitor, visitors, citizens, now);
            }
        }
        for (int i = 0; i < citizens.size(); i++) {
            Citizen citizen = citizens.get(i);
            for (int j = i + 1; j < citizens.size() && citizen.mayChat(now); j++) {
                Citizen other = citizens.get(j);
                if (other.mayChat(now) && within(MEETING, citizen, other)) {
                    cross(citizen, other, now);
                }
            }
        }
        open.forEach(Talk::lookAtEachOther);
    }

    private void approach(Visitor visitor, Collection<Visitor> visitors, List<Citizen> citizens, int now) {
        double reach = settings.rumors().teaserDistance();
        Citizen nearest = nearest(visitor, citizens, reach * reach);
        if (nearest == null || nearest.talk() != null || busy(nearest)) {
            return;
        }
        if (!visitor.sees(world, nearest.x(), nearest.y() + 1.6, nearest.z())) {
            visitor.leaveAlone(now + 40);
            return;
        }
        // Tout le groupe a entendu : personne d'autre n'est abordé juste après.
        for (Visitor companion : visitors) {
            if (companion.distanceSquared(nearest.x(), nearest.y(), nearest.z()) <= reach * reach) {
                companion.leaveAlone(now + settings.rumors().cooldownSeconds() * 20);
            }
        }
        Rumor rumor = nearest.hasTold(visitor, now) ? null : gossip.rumorFor(visitor.id());
        Talk talk = start(List.of(nearest), visitor, rumor);
        if (rumor == null) {
            talk.then(line(nearest, gossip.smallTalk(world, visitor.player()), null));
        } else {
            talk.then(new Talk.Line(nearest, gossip.teaser(rumor), (int) (settings.rumors().teaserSeconds() * 20), null));
        }
    }

    private static @Nullable Citizen nearest(Visitor visitor, List<Citizen> citizens, double reachSquared) {
        Citizen nearest = null;
        double shortest = reachSquared;
        for (Citizen citizen : citizens) {
            double distance = visitor.distanceSquared(citizen.x(), citizen.y(), citizen.z());
            if (distance <= shortest) {
                nearest = citizen;
                shortest = distance;
            }
        }
        return nearest;
    }

    /** Deux passants se croisent : ils s'arrêtent parfois, si quelqu'un est là pour les entendre. */
    private void cross(Citizen first, Citizen second, int now) {
        Visitor witness = nearestViewer(first);
        if (witness == null || busy(first)) {
            return;
        }
        boolean chatting = random.nextDouble() < settings.rumors().chatChance();
        first.chatAgainAt(now + (chatting ? AFTER_CHAT : AFTER_MEETING));
        second.chatAgainAt(now + (chatting ? AFTER_CHAT : AFTER_MEETING));
        if (!chatting) {
            return;
        }
        Rumor rumor = gossip.rumorFor(witness.id());
        Talk talk = start(List.of(first, second), null, null);
        talk.then(line(first, rumor == null ? gossip.smallTalk(world, null) : rumor.text(), rumor));
        talk.then(line(second, rumor == null ? gossip.smallTalk(world, null) : gossip.reaction(), null));
    }

    private @Nullable Visitor nearestViewer(Citizen citizen) {
        double reach = settings.bubbles().distance();
        Visitor nearest = null;
        double shortest = reach * reach;
        for (Visitor viewer : citizen.viewers()) {
            double distance = viewer.distanceSquared(citizen.x(), citizen.y(), citizen.z());
            if (distance <= shortest) {
                nearest = viewer;
                shortest = distance;
            }
        }
        return nearest;
    }

    /** Un joueur s'adresse à un passant : il dit la fin de sa rumeur, ou en raconte une. */
    void address(Visitor visitor, Citizen citizen, int now) {
        if (visitor.distanceSquared(citizen.x(), citizen.y(), citizen.z()) > ARM * ARM) {
            return;
        }
        int until = now + settings.rumors().cooldownSeconds() * 20;
        Talk talk = citizen.talk();
        if (talk != null) {
            Rumor rest = talk.press();
            if (rest != null) {
                talk.then(line(citizen, rest.text(), rest));
                citizen.told(visitor, until);
            }
            return;
        }
        Rumor rumor = citizen.hasTold(visitor, now) ? null : gossip.rumorFor(visitor.id());
        start(List.of(citizen), visitor, null)
                .then(line(citizen, rumor == null ? gossip.smallTalk(world, visitor.player()) : rumor.text(), rumor));
        if (rumor != null) {
            citizen.told(visitor, until);
        }
        visitor.leaveAlone(until);
    }

    private Talk start(List<Citizen> speakers, @Nullable Visitor listener, @Nullable Rumor secret) {
        Talk talk = new Talk(world, settings.bubbles(), speakers, listener, secret);
        open.add(talk);
        return talk;
    }

    private static Talk.Line line(Citizen speaker, String text, @Nullable Rumor rumor) {
        return new Talk.Line(speaker, text, (int) Math.max(SHORTEST, text.length() * PER_LETTER), rumor);
    }

    private boolean busy(Citizen citizen) {
        for (Talk talk : open) {
            if (within(CORNER, talk.speakers().getFirst(), citizen)) {
                return true;
            }
        }
        return false;
    }

    private static boolean within(double reach, Citizen first, Citizen second) {
        double dx = first.x() - second.x();
        double dy = first.y() - second.y();
        double dz = first.z() - second.z();
        return dx * dx + dy * dy + dz * dz <= reach * reach;
    }
}
