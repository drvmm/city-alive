package fr.drvm.cityalive.dialog;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import fr.drvm.cityalive.CityAlive;
import fr.drvm.cityalive.config.Messages;
import fr.drvm.cityalive.config.Settings;
import fr.drvm.cityalive.rumor.Rumor;
import fr.drvm.cityalive.rumor.RumorDesk;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Les fenêtres pour confier une rumeur, et pour relire celles qui attendent. */
public final class RumorDialogs {

    private static final String TEXT = "text";
    private static final String REASON = "reason";
    private static final int REASON_LENGTH = 120;
    private static final int WIDTH = 300;

    private final CityAlive plugin;

    public RumorDialogs(CityAlive plugin) {
        this.plugin = plugin;
    }

    /** Ce que le joueur a écrit, dans l'ordre des champs. */
    private record Written(String text, String reason) {
    }

    /** @param draft texte déjà écrit, après une erreur par exemple */
    public void propose(Player player, String draft) {
        Messages messages = plugin.messages();
        Settings.Players rules = plugin.settings().players();
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogBody.plainMessage(messages.get("propose.body"), WIDTH));
        if (rules.price() > 0) {
            body.add(DialogBody.plainMessage(messages.get("propose.price", Messages.tag("price", rules.price()),
                    Messages.tag("currency", plugin.itemNames().name(new ItemStack(rules.currency())))), WIDTH));
        }
        show(player, messages.get("propose.title"), body, List.of(textInput("propose.label", draft)), List.of(
                button(player, "propose.confirm", (author, written) -> {
                    RumorDesk.Outcome outcome = plugin.rumors().proposeAsPlayer(author, written.text());
                    plugin.answer(author, outcome);
                    if (outcome == RumorDesk.Outcome.EMPTY || outcome == RumorDesk.Outcome.TOO_LONG
                            || outcome == RumorDesk.Outcome.FORBIDDEN_WORD) {
                        propose(author, written.text());
                    }
                })), "propose.cancel");
    }

    /** Montre la plus ancienne rumeur que ce membre du staff peut valider, puis la suivante. */
    public void review(Player reviewer) {
        Messages messages = plugin.messages();
        List<Rumor> waiting = plugin.rumors().waitingFor(reviewer);
        if (waiting.isEmpty()) {
            messages.send(reviewer, "review.none");
            return;
        }
        Rumor rumor = waiting.getFirst();
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogBody.plainMessage(messages.get("review.body", Messages.tag("count", waiting.size())), WIDTH));
        if (reviewer.hasPermission(RumorDesk.SEE_AUTHOR)) {
            body.add(DialogBody.plainMessage(plugin.origin(rumor), WIDTH));
        }
        show(reviewer, messages.get("review.title"), body, List.of(
                textInput("review.text", rumor.text()),
                DialogInput.text(REASON, messages.get("review.reason")).width(WIDTH).maxLength(REASON_LENGTH).build()
        ), List.of(
                button(reviewer, "review.accept", (staff, written) -> {
                    boolean done = plugin.rumors().accept(staff, rumor, written.text());
                    messages.send(staff, done ? "review.accepted" : "review.failed");
                    review(staff);
                }),
                button(reviewer, "review.reject", (staff, written) -> {
                    boolean done = plugin.rumors().reject(staff, rumor, written.reason());
                    messages.send(staff, done ? "review.rejected" : "review.failed");
                    review(staff);
                })), "review.later");
    }

    private TextDialogInput textInput(String label, String initial) {
        int longest = plugin.settings().rumors().maxLength();
        String kept = initial.length() > longest ? initial.substring(0, longest) : initial;
        return DialogInput.text(TEXT, plugin.messages().get(label)).width(WIDTH).maxLength(longest).initial(kept)
                .multiline(TextDialogInput.MultilineOptions.create(4, 60)).build();
    }

    private void show(Player player, Component title, List<DialogBody> body, List<? extends DialogInput> inputs,
            List<ActionButton> buttons, String close) {
        ActionButton exit = ActionButton.builder(plugin.messages().get(close)).build();
        player.showDialog(Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(title).body(body).inputs(List.copyOf(inputs)).build())
                .type(DialogType.multiAction(buttons, exit, buttons.size()))));
    }

    private ActionButton button(Player player, String label, BiConsumer<Player, Written> action) {
        DialogAction click = DialogAction.customClick((response, _) -> {
            String text = response.getText(TEXT);
            String reason = response.getText(REASON);
            Written written = new Written(text == null ? "" : text, reason == null ? "" : reason);
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    action.accept(player, written);
                }
            });
        }, ClickCallback.Options.builder().uses(1).lifetime(Duration.ofMinutes(15)).build());
        return ActionButton.builder(plugin.messages().get(label)).action(click).build();
    }
}
