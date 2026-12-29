package fr.drvm.cityalive.protocol;

import java.util.ArrayList;
import java.util.List;

import io.netty.channel.Channel;
import io.netty.util.concurrent.AbstractEventExecutor;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

/** Ce qu'un joueur va recevoir. Tout part en un seul envoi, que son jeu applique d'un coup. */
public class Outbox {

    private final ServerGamePacketListenerImpl connection;
    private List<Packet<? super ClientGamePacketListener>> waiting = new ArrayList<>();

    public Outbox(Player player) {
        connection = ((CraftPlayer) player).getHandle().connection;
    }

    final void add(Packet<? super ClientGamePacketListener> packet) {
        waiting.add(packet);
    }

    public final void flush() {
        if (waiting.isEmpty()) {
            return;
        }
        // La liste envoyée est lue plus tard par le réseau : elle ne doit plus changer.
        post(waiting.size() == 1 ? waiting.getFirst() : new ClientboundBundlePacket(waiting));
        waiting = new ArrayList<>();
    }

    /**
     * Confie le paquet au réseau sans réveiller son fil d'exécution : à la fin de chaque tick, le serveur le réveille de
     * toute façon pour vider ce qui attend. Un réveil coûte bien plus cher que tout le calcul des pas.
     */
    private void post(Packet<? super ClientGamePacketListener> packet) {
        Channel channel = connection.connection.channel;
        if (channel.eventLoop() instanceof AbstractEventExecutor network) {
            network.lazyExecute(() -> {
                if (channel.isOpen()) {
                    channel.write(packet, channel.voidPromise());
                }
            });
        } else {
            connection.send(packet);
        }
    }
}
