package fr.drvm.cityalive.command;

import java.util.List;
import java.util.function.BiConsumer;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.drvm.cityalive.CityAlive;
import fr.drvm.cityalive.config.Messages;
import fr.drvm.cityalive.rumor.Rumor;
import fr.drvm.cityalive.rumor.RumorDesk;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /rumor : confier une rumeur, et pour le staff, les ajouter, les relire et les retirer. */
public final class RumorCommand {

    private final CityAlive plugin;

    public RumorCommand(CityAlive plugin) {
        this.plugin = plugin;
    }

    public LiteralCommandNode<CommandSourceStack> register(Commands commands) {
        LiteralCommandNode<CommandSourceStack> command = Commands.literal("rumor")
                .requires(source -> plugin.rumors().welcomes(source.getSender()) || isStaff(source.getSender()))
                .executes(context -> open(context.getSource().getSender()))
                .then(Commands.literal("propose")
                        .requires(source -> source.getSender() instanceof Player && plugin.rumors().welcomes(source.getSender()))
                        .executes(context -> open(context.getSource().getSender()))
                        .then(Commands.argument("text", StringArgumentType.greedyString()).executes(context -> {
                            Player player = (Player) context.getSource().getSender();
                            plugin.answer(player, plugin.rumors().proposeAsPlayer(player, StringArgumentType.getString(context, "text")));
                            return Command.SINGLE_SUCCESS;
                        })))
                .then(Commands.literal("add").requires(source -> source.getSender().hasPermission(RumorDesk.STAFF))
                        .then(Commands.argument("text", StringArgumentType.greedyString()).executes(context -> {
                            CommandSender sender = context.getSource().getSender();
                            plugin.answer(sender, plugin.rumors().proposeAsStaff(sender, StringArgumentType.getString(context, "text")));
                            return Command.SINGLE_SUCCESS;
                        })))
                .then(Commands.literal("list").requires(source -> source.getSender().hasPermission(RumorDesk.STAFF))
                        .executes(context -> list(context.getSource().getSender())))
                .then(Commands.literal("remove").requires(source -> source.getSender().hasPermission(RumorDesk.STAFF))
                        .then(reference(false).executes(context -> with(context, (sender, rumor) ->
                                plugin.messages().send(sender, plugin.rumors().remove(rumor) ? "rumor.removed" : "rumor.unknown")))))
                .then(Commands.literal("review").requires(source -> RumorDesk.isReviewer(source.getSender()))
                        .executes(context -> review(context.getSource().getSender())))
                .then(Commands.literal("approve").requires(source -> RumorDesk.isReviewer(source.getSender()))
                        .then(reference(true).executes(context -> with(context, (sender, rumor) ->
                                plugin.messages().send(sender, plugin.rumors().accept(sender, rumor, rumor.text())
                                        ? "review.accepted" : "review.failed")))))
                .then(Commands.literal("reject").requires(source -> RumorDesk.isReviewer(source.getSender()))
                        .then(reference(true).executes(context -> with(context, (sender, rumor) -> reject(sender, rumor, "")))
                                .then(Commands.argument("reason", StringArgumentType.greedyString())
                                        .executes(context -> with(context, (sender, rumor) ->
                                                reject(sender, rumor, StringArgumentType.getString(context, "reason")))))))
                .build();
        commands.register(command, "Les rumeurs de la ville");
        return command;
    }

    private static boolean isStaff(CommandSender sender) {
        return sender.hasPermission(RumorDesk.STAFF) || RumorDesk.isReviewer(sender);
    }

    private int open(CommandSender sender) {
        if (sender instanceof Player player && plugin.rumors().welcomes(player)) {
            plugin.dialogs().propose(player, "");
        } else {
            plugin.messages().send(sender, "rumor.help");
        }
        return Command.SINGLE_SUCCESS;
    }

    private int review(CommandSender sender) {
        if (sender instanceof Player player) {
            plugin.dialogs().review(player);
            return Command.SINGLE_SUCCESS;
        }
        List<Rumor> waiting = plugin.rumors().waitingFor(sender);
        if (waiting.isEmpty()) {
            plugin.messages().send(sender, "review.none");
        }
        waiting.forEach(rumor -> sender.sendMessage(line(sender, rumor)));
        return Command.SINGLE_SUCCESS;
    }

    private void reject(CommandSender sender, Rumor rumor, String reason) {
        plugin.messages().send(sender, plugin.rumors().reject(sender, rumor, reason) ? "review.rejected" : "review.failed");
    }

    private int list(CommandSender sender) {
        List<Rumor> all = plugin.rumors().book().all();
        plugin.messages().send(sender, all.isEmpty() ? "rumor.none" : "rumor.list", Messages.tag("count", all.size()));
        all.forEach(rumor -> sender.sendMessage(line(sender, rumor)));
        return Command.SINGLE_SUCCESS;
    }

    private Component line(CommandSender sender, Rumor rumor) {
        String state = rumor.pending() ? "waiting" : rumor.circulates(System.currentTimeMillis()) ? "running" : "soon";
        Component line = plugin.messages().get("rumor.line." + state,
                Messages.tag("id", rumor.reference()), Messages.tag("rumor", rumor.text()));
        return sender.hasPermission(RumorDesk.SEE_AUTHOR) ? line.appendSpace().append(plugin.origin(rumor)) : line;
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> reference(boolean waiting) {
        return Commands.argument("id", StringArgumentType.word()).suggests((context, suggestions) -> {
            CommandSender sender = context.getSource().getSender();
            (waiting ? plugin.rumors().waitingFor(sender) : plugin.rumors().book().all()).stream()
                    .map(Rumor::reference).filter(id -> id.startsWith(suggestions.getRemainingLowerCase()))
                    .forEach(suggestions::suggest);
            return suggestions.buildFuture();
        });
    }

    private int with(CommandContext<CommandSourceStack> context, BiConsumer<CommandSender, Rumor> action) {
        CommandSender sender = context.getSource().getSender();
        Rumor rumor = plugin.rumors().book().find(StringArgumentType.getString(context, "id"));
        if (rumor == null) {
            plugin.messages().send(sender, "rumor.unknown");
        } else {
            action.accept(sender, rumor);
        }
        return Command.SINGLE_SUCCESS;
    }
}
