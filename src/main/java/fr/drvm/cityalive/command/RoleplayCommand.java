package fr.drvm.cityalive.command;

import com.mojang.brigadier.Command;
import fr.drvm.cityalive.CityAlive;
import fr.drvm.cityalive.npc.Roleplay;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;

/** /rp : chacun affiche ou masque les passants pour soi. */
public final class RoleplayCommand {

    private final CityAlive plugin;

    public RoleplayCommand(CityAlive plugin) {
        this.plugin = plugin;
    }

    public void register(Commands commands) {
        commands.register(Commands.literal("rp")
                .requires(source -> source.getSender() instanceof Player player
                        && player.hasPermission(Roleplay.SEE) && player.hasPermission(Roleplay.CHOOSE))
                .executes(context -> {
                    Player player = (Player) context.getSource().getSender();
                    boolean shown = plugin.roleplay().toggle(player);
                    plugin.crowd().hurry();
                    plugin.messages().send(player, shown ? "rp.shown" : "rp.hidden");
                    return Command.SINGLE_SUCCESS;
                })
                .build(), "Affiche ou masque les passants");
    }
}
