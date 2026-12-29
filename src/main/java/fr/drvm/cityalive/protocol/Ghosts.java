package fr.drvm.cityalive.protocol;

import java.util.Collection;
import java.util.List;

import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;

/**
 * L'équipe des passants que l'on traverse sans être poussé, quand les collisions sont désactivées : hors de toute
 * équipe, le jeu les fait se bousculer de lui-même. Elle n'existe que chez les joueurs, le tableau des scores du
 * serveur n'en sait rien.
 */
public final class Ghosts {

    private final PlayerTeam team = new PlayerTeam(new Scoreboard(), "cityalive");

    public Ghosts() {
        team.setCollisionRule(Team.CollisionRule.NEVER);
    }

    /** À envoyer avant le premier passant. */
    public void create(Outbox viewer) {
        viewer.add(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(team, true));
    }

    public void remove(Outbox viewer) {
        viewer.add(ClientboundSetPlayerTeamPacket.createRemovePacket(team));
    }

    public void welcome(Outbox viewer, Puppet puppet) {
        Collection<String> members = List.of(puppet.uuid().toString());
        viewer.add(ClientboundSetPlayerTeamPacket.createMultiplePlayerPacket(team, members,
                ClientboundSetPlayerTeamPacket.Action.ADD));
    }
}
