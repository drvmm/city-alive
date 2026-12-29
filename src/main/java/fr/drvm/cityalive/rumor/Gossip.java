package fr.drvm.cityalive.rumor;

import java.util.Arrays;
import java.util.UUID;
import java.util.random.RandomGenerator;

import fr.drvm.cityalive.config.Messages;
import fr.drvm.cityalive.outfit.Outfits;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Ce que les passants ont à dire. Rien n'y trahit d'où vient une rumeur. */
public final class Gossip {

    /** Ce qu'on entend d'une rumeur en passant. */
    private static final int TEASER_WORDS = 5;

    /** Une remarque sur deux porte sur la tenue du joueur, s'il en a une qui se remarque. */
    private static final double OUTFIT_CHANCE = 0.5;

    private final RumorBook book;
    private final RandomGenerator random;
    private Messages messages;
    private Outfits outfits = Outfits.NONE;

    public Gossip(RumorBook book, Messages messages, RandomGenerator random) {
        this.book = book;
        this.messages = messages;
        this.random = random;
    }

    public void configure(Messages messages, Outfits outfits) {
        this.messages = messages;
        this.outfits = outfits;
    }

    public @Nullable Rumor rumorFor(UUID listener) {
        return book.pick(listener, System.currentTimeMillis(), random);
    }

    public void heard(UUID listener, Rumor rumor) {
        book.heard(listener, rumor);
    }

    public String teaser(Rumor rumor) {
        return messages.oneOf(random, "speech.teasers", Messages.tag("start", start(rumor.text())));
    }

    /** Les premiers mots, sans jamais tout dire. */
    static String start(String text) {
        String[] words = text.strip().split("\\s+");
        int kept = Math.max(1, Math.min(TEASER_WORDS, words.length / 2));
        return String.join(" ", Arrays.copyOf(words, kept)).replaceAll("[\\p{Punct}…]+$", "");
    }

    public String reaction() {
        return messages.oneOf(random, "speech.reactions");
    }

    /** @param listener le joueur à qui le passant s'adresse, s'il y en a un */
    public String smallTalk(World world, @Nullable Player listener) {
        String outfit = listener == null || random.nextDouble() >= OUTFIT_CHANCE ? null : outfits.worn(listener);
        String remark = outfit == null ? "" : messages.oneOf(random, "speech.outfits", Messages.tag("look", outfit));
        if (!remark.isEmpty()) {
            return remark;
        }
        String moment = world.hasStorm() ? "rain" : world.isDayTime() ? "day" : "night";
        return messages.oneOf(random, "speech.small-talk." + moment);
    }
}
