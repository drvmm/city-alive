package fr.drvm.cityalive.command;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.drvm.cityalive.CityAlive;
import fr.drvm.cityalive.config.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

/**
 * {@code /city help}, lue dans l'arbre des commandes : chacun n'y voit que celles qu'il peut utiliser.
 * Une nouvelle commande y apparaît d'elle-même, avec son texte de messages.yml, sous {@code help}.
 */
final class Help {

    private static final String CITY = "/city ";

    private final CityAlive plugin;
    private final List<Entry> entries = new ArrayList<>();

    /**
     * @param city   ce qui suit {@code /city}
     * @param others les autres commandes du plugin
     */
    Help(CityAlive plugin, Collection<CommandNode<CommandSourceStack>> city, List<LiteralCommandNode<CommandSourceStack>> others) {
        this.plugin = plugin;
        city.forEach(node -> entries.add(new Entry(CITY + node.getName(), "help." + node.getName(), node)));
        others.forEach(node -> entries.add(new Entry("/" + node.getName(), "help." + node.getName(), node)));
    }

    /** Une commande, ou un groupe de commandes qui a sa propre page. */
    private record Entry(String command, String key, CommandNode<CommandSourceStack> node) {

        List<Entry> children() {
            return node.getChildren().stream().filter(LiteralCommandNode.class::isInstance)
                    .map(child -> new Entry(command + " " + child.getName(), key + "." + child.getName(), child)).toList();
        }

        boolean isGroup() {
            return !children().isEmpty();
        }

        /** La commande et ce qu'elle attend : {@code <obligatoire>}, {@code [facultatif]}. */
        String usage() {
            StringBuilder usage = new StringBuilder(command);
            CommandNode<CommandSourceStack> last = node;
            while (last != null) {
                boolean optional = last.getCommand() != null;
                last = last.getChildren().stream().filter(ArgumentCommandNode.class::isInstance).findFirst().orElse(null);
                if (last != null) {
                    usage.append(optional ? " [" : " <").append(last.getName()).append(optional ? "]" : ">");
                }
            }
            return usage.toString();
        }

        /** La commande prête à compléter : une espace à la fin seulement si elle attend une suite. */
        String typed() {
            return usage().equals(command) ? command : command + " ";
        }
    }

    LiteralArgumentBuilder<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> help = Commands.literal("help").executes(this::summary);
        for (Entry entry : entries) {
            if (entry.isGroup()) {
                help.then(Commands.literal(entry.node().getName()).requires(entry.node()::canUse)
                        .executes(context -> show(context, entry.children())));
            }
        }
        return help;
    }

    int summary(CommandContext<CommandSourceStack> context) {
        return show(context, entries);
    }

    private int show(CommandContext<CommandSourceStack> context, List<Entry> shown) {
        CommandSourceStack source = context.getSource();
        plugin.messages().send(source.getSender(), "help.title");
        shown.stream().filter(entry -> entry.node().canUse(source)).map(this::line).forEach(source.getSender()::sendMessage);
        return Command.SINGLE_SUCCESS;
    }

    /**
     * Un clic écrit la commande dans le chat sans la lancer : le jeu demande une confirmation à chaque clic qui lance
     * une commande soumise à une permission.
     */
    private Component line(Entry entry) {
        boolean group = entry.isGroup();
        Component about = plugin.messages().get(group ? entry.key() + ".about" : entry.key());
        return plugin.messages().get("help.line", Messages.tag("command", group ? entry.command() + " …" : entry.usage()),
                        Placeholder.component("about", about))
                .clickEvent(ClickEvent.suggestCommand(group ? CITY + "help " + entry.node().getName() : entry.typed()));
    }
}
