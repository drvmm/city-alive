package fr.drvm.cityalive.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.drvm.cityalive.CityAlive;
import fr.drvm.cityalive.npc.Roleplay;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;

/** /rp : chacun affiche ou masque les passants pour soi. */
public final class RoleplayCommand {

    private final CityAlive plugin;

    public RoleplayCommand(CityAlive plugin) {
        this.plugin = plugin;
    }

    public LiteralCommandNode<CommandSourceStack> register(Commands commands) {
        LiteralCommandNode<CommandSourceStack> command = Commands.literal("rp")
                .requires(source -> source.getSender() instanceof Player player
                        && player.hasPermission(Roleplay.SEE) && player.hasPermission(Roleplay.CHOOSE))
                .executes(context -> {
                    Player player = (Player) context.getSource().getSender();
                    boolean shown = plugin.roleplay().toggle(player);
                    plugin.crowd().hurry();
                    plugin.messages().send(player, shown ? "rp.shown" : "rp.hidden");
                    return Command.SINGLE_SUCCESS;
                })
                .build();
        commands.register(command, "Affiche ou masque les passants");
        return command;
    }
}
